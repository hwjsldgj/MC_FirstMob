package com.example.hush;

import com.example.hush.entity.YaoYongshouEntity;
import com.example.hush.registry.ModEntities;
import com.example.hush.registry.ModItems;
import com.example.hush.registry.ModSounds;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemGroups;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Hush implements ModInitializer {
	public static final String MOD_ID = "hush";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModEntities.register();
		ModItems.register();
		ModSounds.register();

		// 死亡必须立即清掉挑衅者资格/愤怒与锁定：否则玩家死后立刻断开会被当成普通离线而保留资格。
		// 离线/旁观本身不清资格，由实体每 tick 保留账本、仅清实体级目标引用。
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
			if (!(entity instanceof ServerPlayerEntity player)) {
				return;
			}
			MinecraftServer server = player.getServer();
			if (server == null) {
				return;
			}
			for (ServerWorld world : server.getWorlds()) {
				for (Entity candidate : world.iterateEntities()) {
					if (candidate instanceof YaoYongshouEntity yao) {
						yao.forgetPlayerOnDeath(player.getUuid());
					}
				}
			}
		});

		// 把刷怪蛋放进创造模式「刷怪蛋」页签
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS)
				.register(entries -> entries.add(ModItems.YAO_YONGSHOU_SPAWN_EGG));

		LOGGER.info("[Hush] 姚永寿已注册");
	}

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}
}
