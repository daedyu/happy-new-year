package com.daedyu.happyNewYear

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.title.Title
import org.bukkit.Sound
import org.bukkit.World
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.player.PlayerBedEnterEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.plugin.java.JavaPlugin
import java.time.*

@Suppress("unused")
class HappyNewYear : JavaPlugin(), Listener {
    private var newYearTriggered = false
    private var countdownStarted = false

    private val zoneId: ZoneId = ZoneId.of("Asia/Seoul")
    
    private val testYear = 2025
    private val testMonth = 12
    private val testDay = 31
    private val testHour = 2
    private val testMinute = 40

    override fun onEnable() {
        logger.info("플러그인이 활성화되었습니다")

        server.pluginManager.registerEvents(this, this)

        // 1초마다 실행
        server.scheduler.runTaskTimer(this, Runnable {
            syncWorldTime()
            checkNewYear2026()
        }, 0L, 20L)
    }

    private fun syncWorldTime() {
        val now = LocalTime.now(zoneId)

        val totalSeconds = now.hour * 3600 + now.minute * 60 + now.second

        // 86400초 = 24000 tick
        // 실제 시간 0시(자정) = 마인크래프트 18000 tick (자정)
        // 실제 시간 6시(아침) = 마인크래프트 0 tick (일출)
        val minecraftTime = (((totalSeconds / 86400.0) * 24000) - 6000).toLong()

        for (world: World in server.worlds) {
            world.time = if (minecraftTime < 0) minecraftTime + 24000 else minecraftTime
        }
    }

    private fun isRealNewYear(now: LocalDateTime): Boolean {
        return now.year == 2026 &&
                now.month == Month.JANUARY &&
                now.dayOfMonth == 1 &&
                now.hour == 0 &&
                now.minute == 0
    }

    private fun isTestTime(now: LocalDateTime): Boolean {
        return now.year == testYear &&
                now.month == Month.of(testMonth) &&
                now.dayOfMonth == testDay &&
                now.hour == testHour &&
                now.minute == testMinute
    }

    private fun checkNewYear2026() {
        val now = LocalDateTime.now(zoneId)
        
        val secondsUntilNewYear = getSecondsUntilNewYear(now)
        
        if (!countdownStarted && secondsUntilNewYear in 1..10) {
            countdownStarted = true
            startCountdown(secondsUntilNewYear.toInt())
        }
        
        if (!newYearTriggered && (isRealNewYear(now) || isTestTime(now))) {
            newYearTriggered = true

            server.onlinePlayers.forEach { player ->
                showNewYearEffect(player)
            }

            logger.info("🎉 Happy 2026 이벤트가 실행되었습니다.")
        }
    }
    
    private fun getSecondsUntilNewYear(now: LocalDateTime): Long {
        val newYear = LocalDateTime.of(2026, 1, 1, 0, 0, 0)
        val testTarget = LocalDateTime.of(testYear, testMonth, testDay, testHour, testMinute, 0)
        
        val targetTime = if (now.year == testYear && now.month == Month.of(testMonth) && now.dayOfMonth == testDay) {
            testTarget
        } else {
            newYear
        }
        
        return Duration.between(now, targetTime).seconds
    }
    
    private fun startCountdown(seconds: Int) {
        var remainingSeconds = seconds
        
        val task = server.scheduler.runTaskTimer(this, { task ->
            if (remainingSeconds <= 0) {
                task.cancel()
                return@runTaskTimer
            }
            
            server.onlinePlayers.forEach { player ->
                val title = Component.text(remainingSeconds.toString(), NamedTextColor.YELLOW)
                val subtitle = Component.text("초 남았습니다!", NamedTextColor.WHITE)
                
                player.showTitle(
                    Title.title(
                        title,
                        subtitle,
                        Title.Times.times(
                            Duration.ofMillis(0),
                            Duration.ofMillis(1000),
                            Duration.ofMillis(200)
                        )
                    )
                )
                
                player.playSound(
                    player.location,
                    Sound.BLOCK_NOTE_BLOCK_PLING,
                    1.0f,
                    if (remainingSeconds <= 3) 2.0f else 1.5f
                )
            }
            
            remainingSeconds--
        }, 0L, 20L)
    }

    private fun showNewYearEffect(player: Player) {
        val title = Component.text("🎉 Happy 2026! 🎉", NamedTextColor.GOLD)
        val subtitle = Component.text("새해 복 많이 받으세요", NamedTextColor.WHITE)
        
        player.showTitle(
            Title.title(
                title,
                subtitle,
                Title.Times.times(
                    Duration.ofMillis(500),
                    Duration.ofMillis(5000),
                    Duration.ofMillis(1000)
                )
            )
        )

        player.playSound(player.location, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f)
        
        server.scheduler.runTaskLater(this, Runnable {
            player.playSound(player.location, Sound.ENTITY_ENDER_DRAGON_GROWL, 0.5f, 1.5f)
        }, 10L)
        
        server.scheduler.runTaskLater(this, Runnable {
            player.playSound(player.location, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1.0f, 1.0f)
            player.playSound(player.location, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1.0f, 1.0f)
        }, 20L)
        
        server.scheduler.runTaskLater(this, Runnable {
            player.playSound(player.location, Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 1.0f, 1.0f)
        }, 40L)
    }

    @EventHandler
    fun onBedEnter(event: PlayerBedEnterEvent) {
        event.isCancelled = true
    }

    @EventHandler
    fun onBedRightClick(event: PlayerInteractEvent) {
        if (event.action != Action.RIGHT_CLICK_BLOCK) return
        if (event.hand != EquipmentSlot.HAND) return

        val block = event.clickedBlock ?: return
        if (!block.type.name.endsWith("_BED")) return

        val player = event.player
        player.setRespawnLocation(block.location, true)
        player.sendMessage(Component.text("스폰 포인트가 설정되었습니다.", NamedTextColor.GREEN))
    }
}
