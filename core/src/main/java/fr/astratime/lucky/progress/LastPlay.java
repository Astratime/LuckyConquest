package fr.astratime.lucky.progress;

import fr.astratime.lucky.entities.enemy.EnemyKind;
import fr.astratime.lucky.entities.exploration.Dungeon;
import fr.astratime.lucky.entities.exploration.Place;
import fr.astratime.lucky.entities.tower.Chapter;
import fr.astratime.lucky.i18n.Lang;

/**
 * Le dernier combat lancé par le joueur, pour le bouton « Continuer » du menu principal
 * (2026-12-02) : il relance directement le même mode, au même lieu ou chapitre.
 *
 * @param mode    le mode joué
 * @param dungeon le donjon ({@link Mode#EXPLORATION}), sinon {@code null}
 * @param chapter le chapitre ({@link Mode#HISTOIRE}), sinon {@code null}
 * @param enemy   l'adversaire choisi ({@link Mode#ENTRAINEMENT} libre), sinon {@code null}
 * @param hard    {@code true} en mode difficile (Exploration, Histoire)
 */
public record LastPlay(Mode mode, Dungeon dungeon, Chapter chapter, EnemyKind enemy, boolean hard) {

    /** Les modes qu'on peut reprendre. */
    public enum Mode { EXPLORATION, HISTOIRE, SANS_FIN, CROUPIER, ENTRAINEMENT }

    public static LastPlay exploration(Dungeon dungeon, boolean hard) { return new LastPlay(Mode.EXPLORATION, dungeon, null, null, hard); }
    public static LastPlay story(Chapter chapter, boolean hard)       { return new LastPlay(Mode.HISTOIRE, null, chapter, null, hard); }
    public static LastPlay endless()                                  { return new LastPlay(Mode.SANS_FIN, null, null, null, false); }
    public static LastPlay croupier()                                 { return new LastPlay(Mode.CROUPIER, null, null, null, false); }
    /** @param enemy l'adversaire choisi en Entraînement libre, {@code null} pour l'Entraînement simple */
    public static LastPlay training(EnemyKind enemy)                  { return new LastPlay(Mode.ENTRAINEMENT, null, null, enemy, false); }

    /** @return {@code true} si ce mode (ce lieu, ce chapitre) est toujours ouvert pour {@code profile}. */
    public boolean isOpen(PlayerProfile profile) {
        return switch (mode) {
            case EXPLORATION  -> profile.isOpen(Place.of(dungeon), hard) && (!hard || profile.isExplorationHardOpen());
            case HISTOIRE     -> profile.isOpen(chapter, hard);
            case SANS_FIN     -> profile.isEndlessOpen();
            case CROUPIER     -> profile.isCroupierOpen();
            case ENTRAINEMENT -> enemy == null || profile.hasDefeated(enemy);
        };
    }

    /** @return ce qui suit « Continuer : » sur le bouton (ex : « Donjon du Pique, difficile », « Chapitre 3 »). */
    public String label() {
        String where = switch (mode) {
            case EXPLORATION  -> dungeon.getName();
            case HISTOIRE     -> chapter.getLabel();
            case SANS_FIN     -> Lang.t("Sans fin");
            case CROUPIER     -> Lang.t("Le Croupier");
            case ENTRAINEMENT -> enemy == null ? Lang.t("Entraînement") : enemy.getDisplayName();
        };
        return hard ? Lang.f("{0}, difficile", where) : where;
    }

    /** @return le texte enregistré dans le profil (ex : "EXPLORATION:PIQUE:D"). */
    public String encode() {
        String what = switch (mode) {
            case EXPLORATION  -> dungeon.name();
            case HISTOIRE     -> chapter.name();
            case ENTRAINEMENT -> enemy == null ? "" : enemy.name();
            default           -> "";
        };
        return mode.name() + ":" + what + (hard ? ":D" : "");
    }

    /** @return le dernier combat lu dans {@code text}, ou {@code null} s'il est absent ou illisible. */
    public static LastPlay decode(String text) {
        if (text == null || text.isBlank()) return null;
        String[] parts = text.split(":", -1);
        try {
            Mode mode = Mode.valueOf(parts[0]);
            String what = parts.length > 1 ? parts[1] : "";
            boolean hard = parts.length > 2 && parts[2].equals("D");
            return switch (mode) {
                case EXPLORATION  -> exploration(Dungeon.valueOf(what), hard);
                case HISTOIRE     -> story(Chapter.valueOf(what), hard);
                case SANS_FIN     -> endless();
                case CROUPIER     -> croupier();
                case ENTRAINEMENT -> training(what.isEmpty() ? null : EnemyKind.valueOf(what));
            };
        } catch (IllegalArgumentException unknown) {
            return null;
        }
    }
}
