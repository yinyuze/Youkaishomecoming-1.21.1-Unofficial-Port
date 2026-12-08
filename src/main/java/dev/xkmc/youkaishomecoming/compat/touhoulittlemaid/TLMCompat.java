package dev.xkmc.youkaishomecoming.compat.touhoulittlemaid;

import com.github.tartaricacid.touhoulittlemaid.entity.projectile.EntityDanmaku;
import com.github.tartaricacid.touhoulittlemaid.item.ItemGarageKit;
import dev.xkmc.danmakuapi.api.IDanmakuEntity;
import dev.xkmc.youkaishomecoming.content.entity.youkai.GeneralYoukaiEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public class TLMCompat {

	@SubscribeEvent
	public static void onServerTick(ServerTickEvent.Post event) {
		MaidDanmakuMemory.prune(event.getServer());
	}

	@SubscribeEvent
	public static void onOwnerAttack(LivingDamageEvent.Post event) {
		var source = event.getSource();
		if (event.getNewDamage() > 0 && source.getEntity() instanceof ServerPlayer player &&
				!source.is(DamageTypes.THORNS)) {
			MaidDanmakuTargets.recordOwnerAttack(player, event.getEntity());
		}
	}

	@SubscribeEvent
	public static void onMaidProjectileImpact(ProjectileImpactEvent event) {
		if (event.getProjectile() instanceof EntityDanmaku projectile &&
				event.getRayTraceResult() instanceof EntityHitResult result &&
				!MaidDanmakuTargets.canHit(projectile.getOwner(), result.getEntity())) {
			event.setCanceled(true);
		}
	}

	@SubscribeEvent
	public static void onMaidDanmakuDamage(LivingIncomingDamageEvent event) {
		var source = event.getSource();
		if (source.getDirectEntity() instanceof IDanmakuEntity danmaku &&
				!MaidDanmakuTargets.canHit(danmaku.self().getOwner(), event.getEntity())) {
			event.setCanceled(true);
		}
	}

	@SubscribeEvent
	public static void onInteract(PlayerInteractEvent.EntityInteract event) {
		if (event.getTarget() instanceof GeneralYoukaiEntity e && event.getEntity().isCreative()) {
			if (event.getItemStack().getItem() instanceof ItemGarageKit) {
				if (!event.getTarget().level().isClientSide()) {
					String id = ItemGarageKit.getMaidData(event.getItemStack()).getUnsafe().getString("model_id");
					TouhouSpellCards.setSpell(e, id);
				}
				event.setCancellationResult(InteractionResult.SUCCESS);
				event.setCanceled(true);
			}
		}
	}

}
