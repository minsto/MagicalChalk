package com.mickdev.magicalchalk.client.builder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;

/** Freezes player movement while block/tool pickers are open. */
@EventBusSubscriber(modid = com.mickdev.magicalchalk.MagicalChalk.MODID, value = Dist.CLIENT)
public final class BuilderMovementLock {

    private static Vec3 lockedPos;
    private static float lockedYaw;
    private static float lockedPitch;
    private static boolean wasFrozen;
    private static boolean wasMouseGrabbed;

    private BuilderMovementLock() {
    }

    @SubscribeEvent
    public static void onClientTickPre(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            apply(mc);
        }
    }

    @SubscribeEvent
    public static void onClientTickPost(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && BuilderClientState.isMovementFrozen()) {
            apply(mc);
        }
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!BuilderClientState.isMovementFrozen()) {
            return;
        }
        zeroInput(event.getInput());
    }

    public static void tick(Minecraft mc) {
        apply(mc);
    }

    private static void apply(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) {
            wasFrozen = false;
            return;
        }

        boolean frozen = BuilderClientState.isMovementFrozen();
        if (frozen) {
            if (!wasFrozen) {
                lockedPos = player.position();
                lockedYaw = player.getYRot();
                lockedPitch = player.getXRot();
                wasMouseGrabbed = mc.mouseHandler.isMouseGrabbed();
                if (wasMouseGrabbed) {
                    mc.mouseHandler.releaseMouse();
                }
                wasFrozen = true;
            }
            player.setPos(lockedPos);
            player.setDeltaMovement(Vec3.ZERO);
            player.xxa = 0.0F;
            player.zza = 0.0F;
            player.yya = 0.0F;
            player.setYRot(lockedYaw);
            player.setXRot(lockedPitch);
            if (player.input != null) {
                zeroInput(player.input);
            }
        } else if (wasFrozen) {
            if (wasMouseGrabbed && mc.screen == null) {
                mc.mouseHandler.grabMouse();
            }
            wasFrozen = false;
        }
    }

    private static void zeroInput(Input input) {
        input.forwardImpulse = 0.0F;
        input.leftImpulse = 0.0F;
        input.up = false;
        input.down = false;
        input.left = false;
        input.right = false;
        input.jumping = false;
        input.shiftKeyDown = false;
    }
}
