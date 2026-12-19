package fr.astratime.lucky.platform;

/**
 * La boutique qui a lancé le jeu (Steam), vue du jeu : ses succès. Hors de Steam
 * (développement, zips), c'est {@link #NONE}, qui ne fait rien.
 *
 * <p>Le lanceur de bureau en pose une autre avec {@code LuckyGame#setStorePlatform}
 * quand Steam répond.</p>
 */
public interface StorePlatform {

    /** Aucune boutique : rien ne se passe. */
    StorePlatform NONE = new StorePlatform() { };

    /** @return le nom de la boutique ({@code ""} sans boutique) */
    default String name() { return ""; }

    /**
     * Débloque le succès {@code id} (nom d'API, celui de l'énumération des succès du jeu).
     * Sans effet s'il l'est déjà.
     */
    default void unlock(String id) { }

    /** À chaque image : laisse la boutique traiter ses messages, enregistre les succès en attente. */
    default void update() { }

    /** À la fermeture du jeu. */
    default void dispose() { }
}
