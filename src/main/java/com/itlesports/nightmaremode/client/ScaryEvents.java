package com.itlesports.nightmaremode.client;

import btw.community.nightmaremode.NightmareMode;
import com.itlesports.nightmaremode.mixin.interfaces.SoundManagerAccess;
import com.itlesports.nightmaremode.scary.ScaryEvent;
import com.itlesports.nightmaremode.scary.ScaryAchievements;
import com.itlesports.nightmaremode.scary.ScaryRoster;
import com.itlesports.nightmaremode.util.NightmareKeyBindings;
import com.itlesports.nightmaremode.util.interfaces.EntityPlayerExt;
import com.itlesports.nightmaremode.util.interfaces.ZoomStateAccessor;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.src.*;
import org.lwjgl.input.Keyboard;
import paulscode.sound.SoundSystem;
import com.itlesports.nightmaremode.scary.ScaryClock;

import java.util.Random;
import java.util.ArrayList;
import java.util.List;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;

@Environment(EnvType.CLIENT)
public final class ScaryEvents {
    private static final Random RANDOM = new Random();
    private static final ScaryClock CLOCK = new ScaryClock(RANDOM);
    private static final ScaryRoster ROSTER = new ScaryRoster();
    private static final com.itlesports.nightmaremode.scary.ScaryStare STARE = new com.itlesports.nightmaremode.scary.ScaryStare();
    private static NetClientHandler rosterConnection;
    private static EntityPlayerExt blinkOwner;
    private static final int SCARY_BLINK_LENGTH = 55;
    private static final int HORIZON_BLINK_LENGTH = 25;
    private static final String SOUND_SOURCE = "nm_scary_event";
    private static final String AMBIANCE_SOURCE = "nm_scary_ambiance";
    public static final long ACHIEVEMENT_REMOVED_TOAST_MS = 10_000L;
    private static final int WAVER_PHASE_WAVING = 0;
    private static final int WAVER_PHASE_STARE_LOCK = 1;
    private static final int WAVER_PHASE_BLINK_VANISH = 2;
    private static final String[] TITLES = {"Memories", "Something's Watching", "Not Alone", "It Remembers", "You Looked Back"};
    private static final String[] NAMES = {"Player 2", "Alex_37", "stone981", "James_12", "Herobrine"};
    // add more message previews here.
    private static final ArrayList<String> STEAM_MESSAGES = new ArrayList<>(List.of(
            "hi",
            "hop on",
            "you here?",
            "hello",
            "hop on",
            "wya",
            "im at spawn",
            "oh i see u",
            "is that u?",
            "it's late",
            "had enough?",
            "hey",
            "yo"
            ));
    private static final String[] SOUNDS = {"dig.stone", "random.eat", "random.chestopen", "random.door_close", "step.gravel", "liquid.splash"};
    private static WorldClient world;
    private static EntityClientPlayerMP player;
    private static int dimension;
    private static ScaryEvent active;
    private static boolean forced;
    private static boolean lastEnabled = NightmareMode.scaryEvents;
    private static boolean synchronizedState;
    private static long lastTick = now();
    private static long started;
    private static long deadline;
    private static int progress;
    private static float health;
    private static long busyUntil;
    private static long skyMorning;
    private static int joinsRemaining;
    private static long nextJoin;
    private static long tabStarted;
    private static boolean tabWasDown;
    private static boolean eyeSoundPlayed;
    private static boolean tabSoundPlaying;
    private static long stepDue;
    private static int stepsLeft;
    private static int lastStep;
    private static Vec3 source;
    private static Vec3 figure;
    private static float figureYaw;
    private static String title;
    private static String steamSender;
    private static String steamMessage;
    private static int lastTitle = -1;
    private static ScaryMenu menu;
    private static int waverPhase;
    private static long waverPhaseStart;
    private static Vec3 waverStartPos;
    private static Vec3 waverPos;
    private static float waverYaw;
    private static ResourceLocation waverSkin;
    private static boolean waverEyesSkin;
    private static boolean waverHidden;
    private static boolean zoomLocked;
    private static boolean zoomReleasePending;
    private static long waverNextJump;
    private static long waverJumpStart;
    private static Achievement<?> removedAchievement;
    private static boolean achievementSilhouetteActive;
    private static boolean nullTabWasDown;
    private static long nullFlashUntil;
    private static long nullCooldownUntil;
    private static boolean nullFlashArmed;

    private ScaryEvents() {}
    public static long now() { return System.nanoTime() / 1_000_000L; }

    public static void receive(boolean enabled, ScaryEvent event, boolean cancel) {
        context();
        // a passive off-state resync must not cancel an explicitly forced test while already off.
        if (cancel || (!enabled && (lastEnabled || !forced)) || event != null) clear();
        if (cancel || (!enabled && lastEnabled)) ROSTER.clear();
        NightmareMode.scaryEvents = enabled;
        lastEnabled = enabled;
        synchronizedState = true;
        if (event != null) {
            // only /scary sends a forced event; natural events do not print test guidance.
            String failure = start(event, true);
            if (failure != null) chat("Cannot run " + event.id + ": " + failure);
            else if (event.isMenu()) chat("Open the pause menu to test " + event.id + ". Esc dismisses it.");
            else if (event == ScaryEvent.TAB_EYE) chat("Join flood started. The Tab panel keeps the eye until the players leave in about 15 minutes.");
            else if (event == ScaryEvent.FIGURE) chat("Figure placed about " + Math.round(Math.sqrt(player.getDistanceSq(figure.xCoord, figure.yCoord, figure.zCoord)))
                    + " blocks ahead. Look at it to trigger the blink.");
            else if (event == ScaryEvent.HORIZON_WAVER || event == ScaryEvent.HORIZON_WAVER_EYES) chat("Horizon figure spawned about " + Math.round(Math.sqrt(player.getDistanceSq(waverPos.xCoord, waverPos.yCoord, waverPos.zCoord)))
                    + " blocks away. Zoom in on it (C or V) to trigger, or walk close to make it vanish.");
            else if (event == ScaryEvent.ACHIEVEMENT_REMOVED) chat("Fake achievement removed toast active. Press L or open Achievements from the pause menu.");
            else if (event == ScaryEvent.TAB_NULL && nullFlashArmed) chat("Press and hold Tab to see the Null player list flash.");
        }
    }

    private static void context() {
        Minecraft mc = Minecraft.getMinecraft();
        if (world != mc.theWorld || player != mc.thePlayer || (player != null && dimension != player.dimension)) {
            STARE.reset();
            clear();
            world = mc.theWorld;
            player = mc.thePlayer;
            dimension = player == null ? 0 : player.dimension;
            synchronizedState = false;
            busyUntil = 0;
            if (player != null && rosterConnection != player.sendQueue) {
                ROSTER.clear();
                rosterConnection = player.sendQueue;
            }
            progress = NightmareMode.worldState;
            health = player == null ? 0 : player.getHealth();
            CLOCK.disturb();
            lastTick = now();
            if (world != null && player != null) com.itlesports.nightmaremode.network.ScaryEventNet.requestState();
        }
        if (lastEnabled && !NightmareMode.scaryEvents) { clear(); ROSTER.clear(); }
        lastEnabled = NightmareMode.scaryEvents;
        if (active != null && ((!forced && !NightmareMode.scaryEvents) || world == null || player == null
                || player.isDead || player.getHealth() <= 0 || now() >= deadline
                || (active.isSky() && (!night() || world.getWorldTime() >= skyMorning)))) clear();
    }

    public static void unload() {
        STARE.reset();
        clear();
        ROSTER.clear();
        rosterConnection = null;
        world = null;
        player = null;
        synchronizedState = false;
        CLOCK.disturb();
    }

    public static void majorEvent() {
        if (active == null || !active.isSky()) clear();
        CLOCK.disturb();
    }

    public static void clear() {
        if (blinkOwner != null && (blinkOwner.nightmareMode$getBlinkLength() == SCARY_BLINK_LENGTH
                || blinkOwner.nightmareMode$getBlinkLength() == HORIZON_BLINK_LENGTH)) {
            blinkOwner.nightmareMode$setBlinkLength(0);
        }
        blinkOwner = null;
        active = null;
        forced = false;
        source = figure = null;
        steamSender = null;
        steamMessage = null;
        tabStarted = stepDue = 0;
        tabSoundPlaying = false;
        stepsLeft = 0;
        joinsRemaining = 0;
        waverPhase = WAVER_PHASE_WAVING;
        waverPhaseStart = 0;
        waverStartPos = waverPos = null;
        waverSkin = null;
        waverEyesSkin = false;
        waverHidden = false;
        if (zoomLocked) zoomReleasePending = true;
        zoomLocked = false;
        waverNextJump = waverJumpStart = 0;
        removedAchievement = null;
        achievementSilhouetteActive = false;
        nullFlashArmed = false;
        if (menu != null) {
            menu.restore();
            menu = null;
        }
        SoundSystem sound = soundSystem();
        if (sound != null) {
            sound.stop(SOUND_SOURCE);
            sound.removeSource(SOUND_SOURCE);
            sound.stop(AMBIANCE_SOURCE);
            sound.removeSource(AMBIANCE_SOURCE);
        }
    }

    public static ScaryEvent active() {
        context();
        return active;
    }

    public static long elapsed() { return now() - started; }
    public static long tabElapsed() { return tabStarted == 0 ? -1 : now() - tabStarted; }
    public static String title() { return title; }
    public static String steamSender() { return steamSender; }
    public static String steamMessage() { return steamMessage; }
    public static Vec3 figure() { return figure; }
    public static float figureYaw() { return figureYaw; }
    public static Vec3 waverPos() { return waverPos; }
    public static float waverYaw() { return waverYaw; }
    public static ResourceLocation waverSkin() { return waverSkin; }
    public static boolean waverUsesEyesSkin() { return waverEyesSkin; }
    public static boolean waverVisible() { return isHorizonWaver(active) && waverPos != null && !waverHidden; }
    public static boolean waverCrouching() { return isHorizonWaver(active) && waverPhase == WAVER_PHASE_WAVING && ((now() / 240L) & 1L) == 0L; }
    public static float waverSwingProgress() {
        if (!isHorizonWaver(active) || waverPhase != WAVER_PHASE_WAVING) return 0f;
        return (now() % 280L) / 280.0f;
    }
    public static double waverJumpOffset() {
        if (!isHorizonWaver(active) || waverPhase != WAVER_PHASE_WAVING || waverJumpStart == 0) return 0.0;
        long dt = now() - waverJumpStart;
        if (dt < 0 || dt > 480L) return 0.0;
        double u = dt / 480.0;
        return 4.0 * u * (1.0 - u) * 1.15;
    }
    public static boolean isZoomLocked() { return isHorizonWaver(active) && zoomLocked; }
    public static boolean consumeZoomRelease() {
        if (!zoomReleasePending) return false;
        zoomReleasePending = false;
        return true;
    }
    public static float sensitivityMultiplier() {
        return isHorizonWaver(active) && zoomLocked ? 0.0f : 1.0f;
    }
    private static boolean isHorizonWaver(ScaryEvent event) {
        return event == ScaryEvent.HORIZON_WAVER || event == ScaryEvent.HORIZON_WAVER_EYES;
    }
    public static Achievement<?> removedAchievement() { return removedAchievement; }
    public static boolean isAchievementTrapActive() { return active == ScaryEvent.ACHIEVEMENT_REMOVED; }
    public static boolean isAchievementSilhouetteActive() { return active == ScaryEvent.ACHIEVEMENT_REMOVED && achievementSilhouetteActive; }
    public static void enterAchievementSilhouette() {
        if (active != ScaryEvent.ACHIEVEMENT_REMOVED || achievementSilhouetteActive) return;
        achievementSilhouetteActive = true;
        deadline = Math.max(deadline, now() + 120_000L);
        startHorrorAmbiance();
    }

    private static boolean blocked() {
        return player == null || player.isDead || player.getHealth() <= 0 || player.isPlayerSleeping()
                || !NightmareMode.getInstance().getCanLeaveGame() || BossStatus.statusBarLength > 0;
    }

    public static void tick() {
        context();
        long time = now();
        long delta = time - lastTick;
        lastTick = time;
        if (world == null || player == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        boolean quiet = !blocked() && player.hurtTime == 0
                && !player.isBurning()
                && player.getHealth() >= health && progress == NightmareMode.worldState
                && !NightmareMode.isBloodMoon && !NightmareMode.isEclipse;
        if (player.isSwingInProgress || !player.onGround || player.isInWater()) busyUntil = time + 3000;
        if (quiet && player.ticksExisted % 20 == 0
                && !world.getEntitiesWithinAABB(EntityMob.class, player.boundingBox.expand(12, 6, 12)).isEmpty()) CLOCK.disturb();
        health = player.getHealth();
        progress = NightmareMode.worldState;
        if ((active == null || !active.isSky()) && (blocked() || player.hurtTime > 0 || player.isBurning())) clear();
        if (active != null && !active.isMenu() && !active.isSky() && active != ScaryEvent.ACHIEVEMENT_REMOVED && Keyboard.isKeyDown(Keyboard.KEY_ESCAPE)) clear();
        boolean playing = mc.currentScreen == null && mc.inGameHasFocus && !mc.getIsGamePaused();
        boolean due = CLOCK.advance(delta, playing && NightmareMode.scaryEvents && synchronizedState, quiet,
                active != null || ROSTER.eyeActive(time));

        for (String name : ROSTER.expire(time)) {
            if (!realPlayerName(name)) chat(EnumChatFormatting.YELLOW + name + " has left the game");
        }

        if (active != null) {
            boolean allowedScreen = active.isSky()
                    || (active.isMenu() && (menu == null || mc.currentScreen == menu.screen()))
                    || (active == ScaryEvent.ACHIEVEMENT_REMOVED && (mc.currentScreen instanceof GuiIngameMenu || mc.currentScreen instanceof GuiAchievements));
            if (mc.currentScreen != null && !allowedScreen) clear();
            if (active == ScaryEvent.FOOTSTEPS) tickFootsteps(time);
            if (active == ScaryEvent.FIGURE && elapsed() > 1000 && figure != null && gaze(figure.xCoord, figure.yCoord + 1.8, figure.zCoord) > .997
                    && visible(figure.xCoord, figure.yCoord + 1.8, figure.zCoord)) blink();
            if (isHorizonWaver(active)) tickHorizonWaver(time);
            if (active == ScaryEvent.ACHIEVEMENT_REMOVED && achievementSilhouetteActive) deadline = Math.max(deadline, time + 5000L);
        }
        tickTab(time);

        if (due && active == null && dimension == 0 && time >= busyUntil) {
            // one weighted choice per opportunity; contextual events never get a separate frequency budget.
            int roll = RANDOM.nextInt(1000);
            ScaryEvent event = roll < 30 ? ScaryEvent.DISCORD_NOTIFICATION : roll < 60 ? ScaryEvent.STEAM_NOTIFICATION
                    : roll < 150 ? ScaryEvent.FOOTSTEPS : roll < 330 ? ScaryEvent.SOUND
                    : roll < 440 ? ScaryEvent.CHAT_LAN : roll < 510 ? ScaryEvent.CHAT_CRASH
                    : roll < 610 ? ScaryEvent.CHAT_WHEEL : roll < 720 ? ScaryEvent.CHAT_JOIN
                    : roll < 820 ? ScaryEvent.ACHIEVEMENT : roll < 875 ? ScaryEvent.ACHIEVEMENT_REMOVED
                    : roll < 925 ? ScaryEvent.HORIZON_WAVER : roll < 965 ? ScaryEvent.FIGURE
                    : roll < 983 ? ScaryEvent.MENU_LABELS : roll < 994 ? ScaryEvent.MENU_BLACKOUT
                    : roll < 996 ? ScaryEvent.MENU_EXIT_SPAM
                    : roll < 998 ? ScaryEvent.SKY_EYES : ScaryEvent.SKY_NIGHT;
            if (event.isSky() && (!cave() || !night())) event = ScaryEvent.SOUND;
            if (event == ScaryEvent.CHAT_LAN) {
                ScaryEvent[] chats = {ScaryEvent.CHAT_LAN, ScaryEvent.CHAT_ACHIEVEMENT, ScaryEvent.CHAT_COMMAND,
                        ScaryEvent.CHAT_TIME, ScaryEvent.CHAT_SCREENSHOT, ScaryEvent.CHAT_GAMEMODE};
                event = chats[RANDOM.nextInt(chats.length)];
            }
            String failure = start(event, false);
            if (failure != null) start(ScaryEvent.SOUND, false);
        }
    }

    private static String start(ScaryEvent event, boolean force) {
        if (world == null || player == null) return "no active world/player.";
        if (!force && (!NightmareMode.scaryEvents || !synchronizedState)) return "disabled.";
        if (blocked()) return "death, sleep, a boss or a locked sequence is active.";
        if (player.hurtTime > 0 || player.isBurning()) return "the player is in danger.";
        if ((event == ScaryEvent.FOOTSTEPS || event == ScaryEvent.FIGURE) && !cave()) return "requires an overworld cave below sea level.";
        if (event.isSky() && !cave()) return "start underground in the overworld, below sea level with a ceiling overhead.";
        if (event.isSky() && !night()) return "requires night (world time 13000–22999); it then stays until morning.";
        if (event == ScaryEvent.CHAT_TIME && (!cave() || player.posY >= 40)) return "requires a deep cave.";
        if (isHorizonWaver(event) && !openSky()) return "requires the player to be on the overworld surface.";
        Achievement chatAchievement = event == ScaryEvent.CHAT_ACHIEVEMENT ? ScaryAchievements.pick(RANDOM) : null;
        if (event == ScaryEvent.CHAT_ACHIEVEMENT && chatAchievement == null) return "no achievements in BTW's registered tabs.";
        Achievement<?> unlockedAchievement = event == ScaryEvent.ACHIEVEMENT_REMOVED ? ScaryAchievements.pickUnlocked(player, RANDOM) : null;
        if (event == ScaryEvent.ACHIEVEMENT_REMOVED && unlockedAchievement == null && force) {
            unlockedAchievement = ScaryAchievements.pick(RANDOM);
        }
        if (event == ScaryEvent.ACHIEVEMENT_REMOVED && unlockedAchievement == null) return "player has no unlocked achievements.";
        if ((event == ScaryEvent.BLINK || event == ScaryEvent.FIGURE || isHorizonWaver(event))
                && ((EntityPlayerExt)player).nightmareMode$getBlinkLength() > 0) return "another blink is already active.";
        Vec3 position = event == ScaryEvent.FIGURE ? findFigure()
                : isHorizonWaver(event) ? findHorizonWaver(force) : null;
        if (event == ScaryEvent.FIGURE && position == null) return "needs a visible dry floor 4–6 blocks ahead, with 3 blocks of height and 3 blocks of width for its arms. Stand below Y 60 under a ceiling and face the open space.";
        if (isHorizonWaver(event) && position == null) return "could not find a visible surface spot 40–50 blocks away.";
        clear();
        active = event;
        forced = force;
        started = now();
        deadline = started + 15_000;
        CLOCK.afterEvent();
        switch (event) {
            case FOOTSTEPS -> {
                stepsLeft = 3 + RANDOM.nextInt(4);
                lastStep = (int)player.distanceWalkedOnStepModified;
                source = behind();
            }
            case SOUND -> {
                source = behind(12, 18);
                sound(SOUNDS[RANDOM.nextInt(SOUNDS.length)], source, .65f, 1f, 24f);
                deadline = started + 2500;
            }
            case DISCORD_NOTIFICATION -> {
                Minecraft.getMinecraft().sndManager.playSoundFX("nightmare:nmDiscordNotification", 1.0f, 1.0f);
                deadline = started + 2500;
            }
            case STEAM_NOTIFICATION -> {
                steamSender = NAMES[RANDOM.nextInt(NAMES.length)];
                steamMessage = STEAM_MESSAGES.isEmpty() ? "..." : STEAM_MESSAGES.get(RANDOM.nextInt(STEAM_MESSAGES.size()));
                Minecraft.getMinecraft().sndManager.playSoundFX("nightmare:nmSteamNotification", 1.0f, 1.0f);
                deadline = started + 5000;
            }
            case CHAT_LAN -> { chat("Local game hosted on port " + (49152 + RANDOM.nextInt(16384))); deadline = started + 1000; }
            case CHAT_CRASH -> {
                String[] trace = {"Uncaught exception in java.util.concurrent.ExecutionException",
                        "java.lang.IllegalStateException: Task failed",
                        "  at java.util.concurrent.FutureTask.report(FutureTask.java:122)",
                        "  at java.util.concurrent.FutureTask.get(FutureTask.java:192)",
                        "  at java.util.concurrent.ThreadPoolExecutor.runWorker(ThreadPoolExecutor.java:1142)",
                        "  at java.util.concurrent.ThreadPoolExecutor$Worker.run(ThreadPoolExecutor.java:617)",
                        "  at java.lang.Thread.run(Thread.java:745)",
                        "Caused by: java.lang.NullPointerException", "  ..."};
                for (String line : trace) chat(EnumChatFormatting.RED + line);
                deadline = started + 1000;
            }
            case CHAT_WHEEL -> { player.addChatMessage("message.windMill.notEnoughRoom"); deadline = started + 1000; }
            case CHAT_JOIN -> {
                joinPlayer();
                if (!force && RANDOM.nextInt(24) == 0) {
                    beginJoinFlood();
                } else deadline = started + 1000;
            }
            case TAB_EYE -> { joinPlayer(); beginJoinFlood(); }
            case FIGURE -> { figure = position; figureYaw = player.rotationYaw; deadline = started + 20_000; }
            case BLINK -> beginBlink();
            case ACHIEVEMENT -> {
                int pick = RANDOM.nextInt(TITLES.length - 1);
                if (pick >= lastTitle) pick++;
                lastTitle = pick % TITLES.length;
                title = TITLES[lastTitle];
                deadline = started + 3000;
            }
            case SKY_EYES, SKY_NIGHT -> {
                skyMorning = world.getWorldTime() - Math.floorMod(world.getWorldTime(), 24_000) + 23_000;
                deadline = Long.MAX_VALUE;
            }
            case CHAT_ACHIEVEMENT -> {
                String name = ROSTER.names().isEmpty() ? newPlayerName() : ROSTER.names().get(0);
                chat(EnumChatFormatting.WHITE + name + " Achievement get! [" + EnumChatFormatting.GREEN
                        + I18n.getString(chatAchievement.getName()) + EnumChatFormatting.WHITE + "]");
                deadline = started + 1000;
            }
            case CHAT_COMMAND -> { chat(EnumChatFormatting.RED + "Unknown command. Try /help for a list of commands"); deadline = started + 1000; }
            case CHAT_TIME -> { chat("Set the time to " + (1 + RANDOM.nextInt(23)) * 1000); deadline = started + 1000; }
            case CHAT_SCREENSHOT -> { chat("Saved screenshot as " + EnumChatFormatting.UNDERLINE + screenshotName() + EnumChatFormatting.RESET); deadline = started + 1000; }
            case CHAT_GAMEMODE -> { chat("Your gamemode has been updated"); deadline = started + 1000; }
            case MENU_LABELS, MENU_BLACKOUT, MENU_EXIT_SPAM -> deadline = started + 60_000;
            case HORIZON_WAVER, HORIZON_WAVER_EYES -> {
                waverPos = position;
                waverStartPos = Vec3.createVectorHelper(position.xCoord, position.yCoord, position.zCoord);
                waverYaw = facePlayerYaw(position.xCoord, position.zCoord);
                waverEyesSkin = (event == ScaryEvent.HORIZON_WAVER_EYES) || (!force && RANDOM.nextInt(8) == 0);
                waverSkin = waverEyesSkin ? null : pickWaverSkin();
                waverHidden = false;
                waverPhase = WAVER_PHASE_WAVING;
                waverPhaseStart = started;
                waverNextJump = started + 800 + RANDOM.nextInt(1200);
                waverJumpStart = 0;
                deadline = started + 45_000;
            }
            case ACHIEVEMENT_REMOVED -> {
                removedAchievement = unlockedAchievement;
                achievementSilhouetteActive = false;
                deadline = started + 15_000;
            }
            case TAB_NULL -> {
                if (tabDown()) {
                    nullFlashUntil = started + 100L;
                    deadline = started + 500L;
                } else {
                    nullFlashArmed = true;
                    deadline = started + 20_000L;
                }
            }
        }
        return null;
    }

    public static void blink() {
        boolean wasForced = forced;
        clear();
        active = ScaryEvent.BLINK;
        forced = wasForced;
        started = now();
        beginBlink();
    }

    private static void beginBlink() {
        blinkOwner = (EntityPlayerExt)player;
        blinkOwner.nightmareMode$setBlinkLength(SCARY_BLINK_LENGTH);
        deadline = now() + 3000;
    }

    public static boolean skyActive() {
        ScaryEvent event = active();
        return event == ScaryEvent.SKY_EYES || event == ScaryEvent.SKY_NIGHT;
    }

    private static void tickTab(long time) {
        if (active == ScaryEvent.TAB_EYE && joinsRemaining > 0 && time >= nextJoin) {
            joinPlayer();
            joinsRemaining--;
            nextJoin = time + 350;
        }
        boolean down = ROSTER.eyeActive(time) && tabDown();
        if (!down && tabSoundPlaying) {
            SoundSystem sound = soundSystem();
            if (sound != null) sound.stop(SOUND_SOURCE);
            tabSoundPlaying = false;
        }
        if (down && !tabWasDown) {
            tabStarted = time;
        }
        if (down && time - tabStarted >= 180 && !eyeSoundPlayed && (active == null || active == ScaryEvent.TAB_EYE)) {
            source = Vec3.createVectorHelper(player.posX, player.posY, player.posZ);
            sound("mob.endermen.stare", source, .28f, .85f);
            eyeSoundPlayed = true;
            tabSoundPlaying = true;
        }
        tabWasDown = down;

        boolean tabNow = tabDown();
        if (tabNow && !nullTabWasDown && !eyePanelActive()) {
            if (nullFlashArmed) {
                nullFlashArmed = false;
                nullFlashUntil = time + 100L;
                if (active == ScaryEvent.TAB_NULL) deadline = Math.min(deadline, time + 500L);
            } else if (NightmareMode.scaryEvents && synchronizedState && time >= nullCooldownUntil && RANDOM.nextInt(1800) < 115) {
                nullFlashUntil = time + 100L;
                nullCooldownUntil = time + 30_000L;
            }
        }
        nullTabWasDown = tabNow;
    }

    public static boolean tabDown() {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.currentScreen == null && mc.gameSettings.keyBindPlayerList.pressed;
    }

    public static boolean eyePanelActive() {
        context();
        return player != null && !player.isDead && ROSTER.eyeActive(now()) && tabDown();
    }

    public static float stareIntensity() {
        boolean visible = eyePanelActive();
        return STARE.update(now(), visible, player != null && !player.isDead && player.getHealth() > 0
                && ROSTER.eyeActive(now()) && Minecraft.getMinecraft().currentScreen == null);
    }

    public static float stareGlitch() { return STARE.glitch(); }

    private static void tickFootsteps(long time) {
        if (!cave() || source == null || gaze(source.xCoord, player.posY, source.zCoord) > .35) { clear(); return; }
        int step = (int)player.distanceWalkedOnStepModified;
        if (stepsLeft > 0 && step != lastStep) {
            lastStep = step;
            if (stepDue == 0 && player.onGround && !player.isSneaking()) stepDue = time + 140 + RANDOM.nextInt(150);
        }
        if (stepDue != 0 && time >= stepDue) {
            source = behind();
            int x = MathHelper.floor_double(player.posX);
            int y = MathHelper.floor_double(player.boundingBox.minY - .1);
            int z = MathHelper.floor_double(player.posZ);
            Block ground = Block.blocksList[world.getBlockId(x, y, z)];
            StepSound stepSound = (ground == null ? Block.stone : ground).getStepSound(world, x, y, z);
            sound(stepSound.getStepSound(), source, stepSound.getStepVolume() * .3f, stepSound.getStepPitch());
            stepDue = 0;
            if (--stepsLeft == 0) deadline = time + 500;
        }
    }

    private static Vec3 behind() {
        return behind(5, 10);
    }

    private static Vec3 behind(double minimum, double maximum) {
        double yaw = Math.toRadians(player.rotationYaw + RANDOM.nextInt(61) - 30);
        double distance = minimum + RANDOM.nextDouble() * (maximum - minimum);
        return Vec3.createVectorHelper(player.posX + Math.sin(yaw) * distance,
                player.boundingBox.minY + .2, player.posZ - Math.cos(yaw) * distance);
    }

    private static boolean cave() {
        return dimension == 0 && player.posY < 60 && !openSky();
    }

    private static boolean openSky() {
        return dimension == 0 && world.canBlockSeeTheSky(MathHelper.floor_double(player.posX),
                MathHelper.floor_double(player.posY), MathHelper.floor_double(player.posZ));
    }

    private static boolean night() {
        long time = Math.floorMod(world.getWorldTime(), 24_000);
        return dimension == 0 && time >= 13_000 && time < 23_000;
    }

    private static Vec3 findFigure() {
        double bodyYaw = Math.toRadians(player.rotationYaw);
        double armX = 1.43 * Math.abs(Math.cos(bodyYaw)) + .13 * Math.abs(Math.sin(bodyYaw));
        double armZ = 1.43 * Math.abs(Math.sin(bodyYaw)) + .13 * Math.abs(Math.cos(bodyYaw));
        for (double distance : new double[]{5, 4, 6}) {
          for (int angle : new int[]{0, 15, -15, 30, -30, 45, -45, 60, -60}) {
            double yaw = Math.toRadians(player.rotationYaw + angle);
            double centerX = player.posX - Math.sin(yaw) * distance;
            double centerZ = player.posZ + Math.cos(yaw) * distance;
            int x = MathHelper.floor_double(centerX);
            int z = MathHelper.floor_double(centerZ);
            for (int offset : new int[]{0, -1, 1, -2, 2}) {
                int y = MathHelper.floor_double(player.boundingBox.minY) + offset;
                if (y < 2 || y > 58 || !world.checkChunksExist(x - 2, y - 1, z - 2, x + 2, y + 3, z + 2)) continue;
                if (!world.doesBlockHaveSolidTopSurface(x, y - 1, z) || world.canBlockSeeTheSky(x, y, z)) continue;
                AxisAlignedBB body = AxisAlignedBB.getBoundingBox(centerX - .35, y, centerZ - .35, centerX + .35, y + 2.8, centerZ + .35);
                AxisAlignedBB arms = AxisAlignedBB.getBoundingBox(centerX - armX, y + 2, centerZ - armZ, centerX + armX, y + 2.25, centerZ + armZ);
                if (!world.getCollidingBoundingBoxes(player, body).isEmpty() || !world.getCollidingBoundingBoxes(player, arms).isEmpty()
                        || world.isAnyLiquid(body) || world.isAnyLiquid(arms)) continue;
                if (visible(centerX, y + 1.8, centerZ) && visible(centerX, y + .3, centerZ)) {
                    return Vec3.createVectorHelper(centerX, y, centerZ);
                }
            }
          }
        }
        return null;
    }

    private static void beginJoinFlood() {
        active = ScaryEvent.TAB_EYE;
        deadline = now() + 5000;
        ROSTER.armEye();
        eyeSoundPlayed = false;
        tabWasDown = false;
        joinsRemaining = 11;
        nextJoin = now() + 350;
    }

    private static void joinPlayer() {
        String name = newPlayerName();
        ROSTER.join(name, now());
        chat(EnumChatFormatting.YELLOW + name + " has joined the game");
    }

    private static String newPlayerName() {
        String name = NAMES[RANDOM.nextInt(NAMES.length)];
        while (ROSTER.names().contains(name) || realPlayerName(name)) name = "Player_" + (100 + RANDOM.nextInt(9900));
        return name;
    }

    private static boolean realPlayerName(String name) {
        if (player == null) return false;
        if (player.username.equalsIgnoreCase(name)) return true;
        for (Object entry : player.sendQueue.playerInfoList) if (((GuiPlayerInfo)entry).name.equalsIgnoreCase(name)) return true;
        return false;
    }

    public static List<GuiPlayerInfo> playerList(NetClientHandler connection) {
        context();
        // vanilla still draws its gray panel and rows, but no names, scores or ping icons.
        if (eyePanelActive()) return java.util.Collections.emptyList();
        List<GuiPlayerInfo> list = new ArrayList<>(connection.playerInfoList);
        if (list.isEmpty() && player != null) list.add(new GuiPlayerInfo(player.username));
        for (String name : ROSTER.names()) {
            if (realPlayerName(name)) continue;
            GuiPlayerInfo entry = new GuiPlayerInfo(name);
            entry.responseTime = 45;
            list.add(entry);
        }
        if (now() < nullFlashUntil && !realPlayerName("Null")) {
            GuiPlayerInfo nullEntry = new GuiPlayerInfo("Null");
            nullEntry.responseTime = 45;
            list.add(nullEntry);
        }
        return list;
    }

    private static String screenshotName() {
        String base = new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss").format(new Date());
        File directory = new File(Minecraft.getMinecraft().mcDataDir, "screenshots");
        String name = base + ".png";
        for (int suffix = 2; new File(directory, name).exists(); suffix++) name = base + "_" + suffix + ".png";
        return name;
    }

    private static boolean visible(double x, double y, double z) {
        return world.clip(player.getPosition(1), Vec3.createVectorHelper(x, y, z)) == null;
    }

    private static double gaze(double x, double y, double z) {
        Vec3 eye = player.getPosition(1);
        return player.getLookVec().dotProduct(Vec3.createVectorHelper(x - eye.xCoord, y - eye.yCoord, z - eye.zCoord).normalize());
    }

    private static void chat(String message) {
        Minecraft.getMinecraft().ingameGUI.getChatGUI().printChatMessage(message);
    }

    private static SoundSystem soundSystem() {
        SoundManager manager = Minecraft.getMinecraft().sndManager;
        return manager == null ? null : ((SoundManagerAccess)manager).getSoundSystem();
    }

    private static void sound(String name, Vec3 position, float volume, float pitch) {
        sound(name, position, volume, pitch, 16f);
    }

    private static void sound(String name, Vec3 position, float volume, float pitch, float range) {
        Minecraft mc = Minecraft.getMinecraft();
        SoundSystem sound = soundSystem();
        if (sound == null || mc.gameSettings.soundVolume == 0) return;
        SoundPoolEntry entry = ((SoundManagerAccess)mc.sndManager).getSoundPoolSounds().getRandomSoundFromSoundPool(name);
        if (entry == null) return;
        sound.stop(SOUND_SOURCE);
        sound.newSource(false, SOUND_SOURCE, entry.getSoundUrl(), entry.getSoundName(), false,
                (float)position.xCoord, (float)position.yCoord, (float)position.zCoord, 2, range);
        sound.setVolume(SOUND_SOURCE, volume * mc.gameSettings.soundVolume);
        sound.setPitch(SOUND_SOURCE, pitch);
        sound.play(SOUND_SOURCE);
    }

    public static void openMenu(GuiIngameMenu screen, java.util.List buttons) {
        ScaryEvent event = active();
        if (event == null || !event.isMenu() || blocked()) return;
        boolean alreadyOpen = menu != null;
        if (alreadyOpen) menu.restore();
        menu = new ScaryMenu(screen, buttons, event, RANDOM);
        if (!alreadyOpen) deadline = now() + 30_000;
    }

    public static void closeMenu(GuiIngameMenu screen) {
        if (menu != null && menu.screen() == screen) clear();
    }

    public static void renderMenu(int mouseX, int mouseY) {
        active();
        if (menu != null) menu.draw(mouseX, mouseY);
    }

    public static GuiButton clickedFake(int mouseX, int mouseY) {
        active();
        return menu == null ? null : menu.clickedFake(mouseX, mouseY);
    }

    public static void screenChanging(GuiScreen next) {
        if (active == null) return;
        if (active.isSky()) return;
        if (active == ScaryEvent.ACHIEVEMENT_REMOVED) {
            if (achievementSilhouetteActive) {
                if (!(next instanceof GuiAchievements)) clear();
                return;
            }
            if (next == null || next instanceof GuiIngameMenu || next instanceof GuiAchievements) return;
            clear();
            return;
        }
        if (next instanceof GuiIngameMenu && active.isMenu() && menu == null) return;
        if (next != null || menu != null) clear();
    }

    private static void triggerHorizonBlink() {
        blinkOwner = (EntityPlayerExt) player;
        blinkOwner.nightmareMode$setBlinkLength(0);
        blinkOwner.nightmareMode$setBlinkLength(HORIZON_BLINK_LENGTH);
    }

    private static boolean isPlayerZooming() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen != null) return false;
        if (NightmareKeyBindings.nmZoomHold != null && Keyboard.isKeyDown(NightmareKeyBindings.nmZoomHold.keyCode)) return true;
        if (mc.gameSettings.fovSetting < -0.5f) return true;
        return mc.entityRenderer instanceof ZoomStateAccessor zoom && zoom.nightmareMode$isToggleZoomActive();
    }

    private static float facePlayerYaw(double x, double z) {
        return (float) (Math.atan2(player.posZ - z, player.posX - x) * 180.0 / Math.PI) - 90.0F;
    }

    private static ResourceLocation pickWaverSkin() {
        List<String> others = new ArrayList<>();
        if (player.sendQueue != null && player.sendQueue.playerInfoList != null) {
            for (Object entry : player.sendQueue.playerInfoList) {
                String name = ((GuiPlayerInfo) entry).name;
                if (name != null && !name.isEmpty()) others.add(name);
            }
        }
        if (others.size() > 1) {
            String chosen = others.get(RANDOM.nextInt(others.size()));
            if (!chosen.equalsIgnoreCase(player.username)) {
                ResourceLocation loc = AbstractClientPlayer.getLocationSkin(chosen);
                AbstractClientPlayer.getDownloadImageSkin(loc, chosen);
                return loc;
            }
        }
        ResourceLocation own = player.getLocationSkin();
        return own != null ? own : AbstractClientPlayer.locationStevePng;
    }

    private static Vec3 findHorizonWaver(boolean force) {
        int[] angles = force
                ? new int[]{0, 10, -10, 22, -22, 35, -35, 55, -55, 85, -85, 130, -130, 180}
                : new int[]{0, 10, -10, 22, -22, 35, -35};
        double[] distances = new double[]{45, 42, 48, 40, 50};
        for (double dist : distances) {
            for (int angle : angles) {
                double yaw = Math.toRadians(player.rotationYaw + angle);
                double cx = player.posX - Math.sin(yaw) * dist;
                double cz = player.posZ + Math.cos(yaw) * dist;
                int x = MathHelper.floor_double(cx);
                int z = MathHelper.floor_double(cz);
                if (!world.getChunkProvider().chunkExists(x >> 4, z >> 4)) continue;
                int y = world.getTopSolidOrLiquidBlock(x, z);
                if (y < 4 || y > 245) continue;
                if (!world.doesBlockHaveSolidTopSurface(x, y - 1, z)) continue;
                if (world.getBlockMaterial(x, y - 1, z).isLiquid() || world.getBlockMaterial(x, y, z).isLiquid()) continue;
                if (world.isBlockOpaqueCube(x, y, z) || world.isBlockOpaqueCube(x, y + 1, z)) continue;
                if (!world.canBlockSeeTheSky(x, y, z)) continue;
                if (visible(x + 0.5, y + 1.5, z + 0.5)) {
                    return Vec3.createVectorHelper(x + 0.5, y, z + 0.5);
                }
            }
        }
        return null;
    }

    public static void applyForcedLook() {
        if (!isHorizonWaver(active) || !zoomLocked || waverHidden) return;
        forceLookAtWaver();
    }

    private static void forceLookAtWaver() {
        if (player == null || waverPos == null) return;
        Vec3 eye = player.getPosition(1.0F);
        double dx = waverPos.xCoord - eye.xCoord;
        double dy = (waverPos.yCoord + 1.55) - eye.yCoord;
        double dz = waverPos.zCoord - eye.zCoord;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float targetYaw = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0F;
        float targetPitch = (float) -(Math.atan2(dy, horiz) * 180.0 / Math.PI);
        float yawDelta = MathHelper.wrapAngleTo180_float(targetYaw - player.rotationYaw);
        float pitchDelta = targetPitch - player.rotationPitch;
        player.rotationYaw += yawDelta * 0.25F;
        player.prevRotationYaw = player.rotationYaw;
        player.rotationPitch = MathHelper.clamp_float(player.rotationPitch + pitchDelta * 0.25F, -90.0F, 90.0F);
        player.prevRotationPitch = player.rotationPitch;
    }

    private static void tickHorizonWaver(long time) {
        if (waverPos == null) { clear(); return; }
        switch (waverPhase) {
            case WAVER_PHASE_WAVING -> {
                double distSq = player.getDistanceSq(waverPos.xCoord, waverPos.yCoord, waverPos.zCoord);
                if (distSq < 20.0 * 20.0) {
                    clear();
                    return;
                }
                waverYaw = facePlayerYaw(waverPos.xCoord, waverPos.zCoord);
                if (time >= waverNextJump) {
                    waverJumpStart = time;
                    waverNextJump = time + 1200 + RANDOM.nextInt(1400);
                }
                if (isPlayerZooming()
                        && gaze(waverPos.xCoord, waverPos.yCoord + 1.35, waverPos.zCoord) > 0.992
                        && visible(waverPos.xCoord, waverPos.yCoord + 1.35, waverPos.zCoord)) {
                    waverPhase = WAVER_PHASE_STARE_LOCK;
                    waverPhaseStart = time;
                    zoomLocked = true;
                    waverJumpStart = 0;
                    deadline = time + 6000L;
                }
            }
            case WAVER_PHASE_STARE_LOCK -> {
                waverYaw = facePlayerYaw(waverPos.xCoord, waverPos.zCoord);
                if (time - waverPhaseStart >= 900L) {
                    waverPhase = WAVER_PHASE_BLINK_VANISH;
                    waverPhaseStart = time;
                    triggerHorizonBlink();
                    deadline = time + 1500L;
                }
            }
            case WAVER_PHASE_BLINK_VANISH -> {
                long dt = time - waverPhaseStart;
                if (!waverHidden) {
                    waverYaw = facePlayerYaw(waverPos.xCoord, waverPos.zCoord);
                }
                if (dt >= 200L && !waverHidden) {
                    waverHidden = true;
                    if (zoomLocked) {
                        zoomLocked = false;
                        zoomReleasePending = true;
                    }
                }
                if (dt >= 650L) {
                    clear();
                }
            }
        }
    }

    private static void startHorrorAmbiance() {
        Minecraft mc = Minecraft.getMinecraft();
        SoundSystem sound = soundSystem();
        if (sound == null || mc.gameSettings.soundVolume == 0) return;
        SoundPoolEntry entry = ((SoundManagerAccess) mc.sndManager).getSoundPoolSounds()
                .getRandomSoundFromSoundPool("nightmare:nmHorrorAmbiance");
        if (entry == null) return;
        sound.stop(AMBIANCE_SOURCE);
        sound.removeSource(AMBIANCE_SOURCE);
        sound.newSource(false, AMBIANCE_SOURCE, entry.getSoundUrl(), entry.getSoundName(), true,
                0.0f, 0.0f, 0.0f, 0, 0.0f);
        sound.setVolume(AMBIANCE_SOURCE, 0.9f * mc.gameSettings.soundVolume);
        sound.setPitch(AMBIANCE_SOURCE, 1.0f);
        sound.play(AMBIANCE_SOURCE);
    }

    private static void setHorrorAmbianceVolume(float factor) {
        Minecraft mc = Minecraft.getMinecraft();
        SoundSystem sound = soundSystem();
        if (sound == null) return;
        sound.setVolume(AMBIANCE_SOURCE, Math.max(0.0f, Math.min(1.0f, factor)) * 0.9f * mc.gameSettings.soundVolume);
    }

    private static void stopHorrorAmbiance() {
        SoundSystem sound = soundSystem();
        if (sound == null) return;
        sound.stop(AMBIANCE_SOURCE);
        sound.removeSource(AMBIANCE_SOURCE);
    }
}
