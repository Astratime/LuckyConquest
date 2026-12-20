package fr.astratime.lucky.input;

/**
 * Ce que le joueur utilise en ce moment : la manette, ou la souris et le clavier.
 * Les indications à l'écran suivent (« A pour continuer » au lieu de « Clic pour
 * continuer », numéros des touches 1 à 8 cachés à la manette), comme Steam le demande
 * pour le Steam Deck. Les lettres sont celles des manettes Xbox et du Steam Deck
 * (A valider, B retour, X clic droit, Y lancer la machine).
 *
 * <p>{@link GamepadInput} signale la manette ; la souris qui bouge ou une touche du
 * clavier ramènent les indications souris et clavier.</p>
 */
public final class InputHints {

    private static volatile boolean pad;

    private InputHints() {}

    /** La manette vient de servir. */
    public static void usePad() { pad = true; }

    /** La souris ou le clavier viennent de servir. */
    public static void useMouseAndKeyboard() { pad = false; }

    /** @return {@code true} si les indications doivent parler des boutons de la manette */
    public static boolean isPad() { return pad; }
}
