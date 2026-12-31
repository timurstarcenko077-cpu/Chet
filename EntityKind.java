package dev.wrench.util;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;

public enum EntityKind {
    PLAYER, HOSTILE, PASSIVE, IGNORED;

    public static EntityKind of(Entity e) {
        if (e instanceof ArmorStandEntity) return IGNORED;
        if (e instanceof PlayerEntity) return PLAYER;
        if (e instanceof Monster) return HOSTILE;
        if (e instanceof LivingEntity) return PASSIVE;
        return IGNORED;
    }
}
