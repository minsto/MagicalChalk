package com.mickdev.magicalchalk.builder;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Per-player undo / redo stacks for builder + structure edits. */
public final class BuilderEditHistory {

    private record BlockChange(BlockPos pos, BlockState before, BlockState after) {}

    private record EditStep(List<BlockChange> changes) {}

    private static final int MAX_STEPS = 32;
    private static final Map<ServerPlayer, Deque<EditStep>> UNDO = new HashMap<>();
    private static final Map<ServerPlayer, Deque<EditStep>> REDO = new HashMap<>();
    private static final Map<ServerPlayer, EditStep> CURRENT = new HashMap<>();

    private BuilderEditHistory() {
    }

    public static void begin(ServerPlayer player) {
        CURRENT.put(player, new EditStep(new ArrayList<>()));
    }

    public static void record(ServerPlayer player, BlockPos pos, BlockState before, BlockState after) {
        if (before.equals(after)) {
            return;
        }
        EditStep step = CURRENT.computeIfAbsent(player, p -> new EditStep(new ArrayList<>()));
        step.changes().add(new BlockChange(pos.immutable(), before, after));
    }

    public static void commit(ServerPlayer player) {
        EditStep step = CURRENT.remove(player);
        if (step == null || step.changes().isEmpty()) {
            return;
        }
        Deque<EditStep> undo = UNDO.computeIfAbsent(player, p -> new ArrayDeque<>());
        undo.addLast(step);
        while (undo.size() > MAX_STEPS) {
            undo.removeFirst();
        }
        REDO.computeIfAbsent(player, p -> new ArrayDeque<>()).clear();
    }

    public static void discard(ServerPlayer player) {
        CURRENT.remove(player);
    }

    public static boolean undo(ServerPlayer player) {
        Deque<EditStep> undo = UNDO.get(player);
        if (undo == null || undo.isEmpty()) {
            return false;
        }
        EditStep step = undo.removeLast();
        ServerLevel level = player.serverLevel();
        List<BlockChange> reversed = new ArrayList<>(step.changes());
        for (int i = reversed.size() - 1; i >= 0; i--) {
            BlockChange change = reversed.get(i);
            if (level.isLoaded(change.pos())) {
                level.setBlock(change.pos(), change.before(), 3);
            }
        }
        REDO.computeIfAbsent(player, p -> new ArrayDeque<>()).addLast(step);
        return true;
    }

    public static boolean redo(ServerPlayer player) {
        Deque<EditStep> redo = REDO.get(player);
        if (redo == null || redo.isEmpty()) {
            return false;
        }
        EditStep step = redo.removeLast();
        ServerLevel level = player.serverLevel();
        for (BlockChange change : step.changes()) {
            if (level.isLoaded(change.pos())) {
                level.setBlock(change.pos(), change.after(), 3);
            }
        }
        UNDO.computeIfAbsent(player, p -> new ArrayDeque<>()).addLast(step);
        return true;
    }

    public static void clear(ServerPlayer player) {
        UNDO.remove(player);
        REDO.remove(player);
        CURRENT.remove(player);
    }
}
