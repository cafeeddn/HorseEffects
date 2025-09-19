package org.blog.horseEffects;

import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Horse;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

public final class HorseEffects extends JavaPlugin implements Listener {

    // ── 설정 ───────────────────────────────────────────────────────────────
    // 창 판정: 네더라이트 도끼 + CustomModelData=3
    private static final int SPEAR_CMD = 3;

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("[HorseEffects] enabled (global horse hit filter)");
    }

    // 전역 말 피격 필터
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onHorseDamage(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Horse horse)) return;

        // 창(CMD=3)으로 친 경우만 들썩임 허용
        boolean spearHit = false;
        if (e.getDamager() instanceof Player p) {
            ItemStack main = p.getInventory().getItemInMainHand();
            spearHit = isSpear(main);
        }

        // 바닐라 연출(들썩 포함)을 막기 위해 이벤트를 취소하고, 우리가 원하는 요소만 재생
        double finalDamage = e.getFinalDamage();
        e.setCancelled(true);

        if (!horse.isValid() || horse.isDead()) return;

        // 데미지 수동 적용
        double max = horse.getAttribute(Attribute.GENERIC_MAX_HEALTH).getValue();
        double now = horse.getHealth();
        double next = Math.max(0.0, now - finalDamage);
        horse.setHealth(next);
        if (next <= 0.0) return; // 사망 시 나머지는 서버 기본 로직에 맡김

        // 소리 + 빨간 피격 깜빡임(HURT)은 항상 재생
        horse.getWorld().playSound(horse.getLocation(), Sound.ENTITY_HORSE_HURT, 1.0f, 1.0f);
        try { horse.playEffect(org.bukkit.EntityEffect.HURT); } catch (Throwable ignored) {}

        // 넉백 재현 (바닐라 느낌)
        Vector kb = new Vector(0, 0, 0);
        var hLoc = horse.getLocation();
        var d = e.getDamager();
        if (d != null) {
            var dir = hLoc.toVector().subtract(d.getLocation().toVector());
            dir.setY(0);
            if (dir.lengthSquared() > 1e-6) {
                dir.normalize();
                kb = dir.multiply(0.35).add(new Vector(0, 0.1, 0));
            }
        }
        horse.setVelocity(horse.getVelocity().add(kb));

        // 들썩임(리어)은 "창"일 때만 재생
        // 들썩임(리어)은 "창"일 때만 재생
        // 들썩임(리어)은 "창"일 때만 재생
        if (spearHit) {
            try {
                // 시도: 1.20.6에 HORSE_ANGRY가 있으면 그대로 실행
                org.bukkit.EntityEffect angry = org.bukkit.EntityEffect.valueOf("HORSE_ANGRY");
                horse.playEffect(angry);
            } catch (IllegalArgumentException ignored) {
                // HORSE_ANGRY 없으면 폴백
                horse.getWorld().playSound(horse.getLocation(), org.bukkit.Sound.ENTITY_HORSE_ANGRY, 1.0f, 1.0f);

                // 현재 공격자 방향 반대로 살짝 튀기기
                org.bukkit.entity.Entity damager = e.getDamager(); // ← 이벤트 안에서만 접근 가능
                org.bukkit.util.Vector add = new org.bukkit.util.Vector(0, 0.22, 0);
                if (damager != null) {
                    var dir = horse.getLocation().toVector().subtract(damager.getLocation().toVector());
                    dir.setY(0);
                    if (dir.lengthSquared() > 1e-6) {
                        dir.normalize();
                        add.add(dir.multiply(0.18));
                    }
                }
                horse.setVelocity(horse.getVelocity().add(add));
            } catch (Throwable ignored) {
                // 다른 예외는 무시
            }
        }


    }

    private boolean isSpear(ItemStack item) {
        if (item == null || item.getType() != org.bukkit.Material.NETHERITE_AXE) return false;
        ItemMeta m = item.getItemMeta();
        return m != null && m.hasCustomModelData() && m.getCustomModelData() == SPEAR_CMD;
    }
}
