package fr.astratime.lucky.entities.actions;

import fr.astratime.lucky.entities.GameRandom;
import fr.astratime.lucky.entities.EnemyMaluses;
import fr.astratime.lucky.entities.ReelGauges;
import fr.astratime.lucky.entities.context.CombatContext;
import fr.astratime.lucky.entities.events.Event;
import fr.astratime.lucky.entities.events.StatusEvent;
import fr.astratime.lucky.i18n.Lang;
import fr.astratime.lucky.popups.EffectPopup;

import java.util.List;
import java.util.Random;

/**
 * Gong (rouleau du Temple du Destin) : une attaque qui résonne ; une fois sur quatre
 * ({@link ReelGauges#GONG_STUN_PERCENT} %), ou à coup sûr avec le Maillet de gong, un rouleau de
 * l'ennemi est étourdi et ne tourne pas à son prochain tirage (un seul par tirage, voir
 * {@link EnemyMaluses#stun()}).
 */
public final class GongAction extends AttackAction {

    private final Random random;
    /** Chances d'étourdir un rouleau, en % (le Gong : {@link ReelGauges#GONG_STUN_PERCENT}, le Tonnerre plus). */
    private final int    stunPercent;

    public GongAction(int baseDamage) { this(baseDamage, ReelGauges.GONG_STUN_PERCENT); }

    /** Le Tonnerre (palier du mode sans fin) : un Gong plus fort, qui étourdit plus souvent. */
    public GongAction(int baseDamage, int stunPercent) { this(baseDamage, stunPercent, GameRandom.live()); }

    /** @param random source d'aléatoire (ex : graine fixe pour des tests reproductibles) */
    public GongAction(int baseDamage, Random random) { this(baseDamage, ReelGauges.GONG_STUN_PERCENT, random); }

    private GongAction(int baseDamage, int stunPercent, Random random) {
        super(baseDamage);
        this.stunPercent = stunPercent;
        this.random      = random;
    }

    @Override
    protected void afterHit(CombatContext context, long damage, List<Event> events) {
        EnemyMaluses maluses = context.getEnemy().getMaluses();
        if (context.getEnemy().isDefeated() || maluses.isStunned()) return;
        boolean sure = context.getPlayer().getLastingEffects().getReelGauges().isGongSure();
        if (sure || random.nextInt(100) < stunPercent) {
            maluses.stun();
            events.add(new StatusEvent(stunPercent == ReelGauges.GONG_STUN_PERCENT ? Lang.t("GONG : UN ROULEAU ÉTOURDI")
                : Lang.t("TONNERRE : UN ROULEAU ÉTOURDI"), EffectPopup.Style.SPECIAL));
        }
    }

    @Override
    public String getDescription() {
        return Lang.f("{0} dégâts de base. {1} % de chances d'étourdir un rouleau de l'ennemi : il ne tourne pas à son "
            + "prochain tirage", getBaseDamage(), stunPercent);
    }
}
