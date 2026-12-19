package fr.astratime.lucky;

import fr.astratime.lucky.screens.SharedAssets;
import com.badlogic.gdx.Game;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import fr.astratime.lucky.i18n.Lang;
import fr.astratime.lucky.entities.Card;
import fr.astratime.lucky.entities.tower.EndlessRewards;
import fr.astratime.lucky.loaders.CardLoader;
import fr.astratime.lucky.platform.StorePlatform;
import fr.astratime.lucky.progress.Achievement;
import fr.astratime.lucky.progress.CrashReport;
import fr.astratime.lucky.progress.GdxProfileStorage;
import fr.astratime.lucky.progress.SaveSlots;
import fr.astratime.lucky.progress.SecureProfileStorage;
import fr.astratime.lucky.progress.PlayerProfile;
import fr.astratime.lucky.screens.GameScreen;
import fr.astratime.lucky.screens.MenuScreen;
import fr.astratime.lucky.settings.AudioSettings;
import fr.astratime.lucky.settings.ScreenMode;
import fr.astratime.lucky.settings.ScreenModeSwitcher;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class LuckyGame extends Game {

    /** SpriteBatch partagé par tous les écrans (créé une seule fois, réutilisé partout). */
    private SpriteBatch batch;
    /** Textures, boutons et bruits communs à tous les écrans (chargés une seule fois). */
    private SharedAssets assets;

    private final ScreenModeSwitcher screenModeSwitcher;

    /** Manette : pilote le pointeur sur tous les écrans (réglable dans Options > Accessibilité). */
    private fr.astratime.lucky.input.GamepadInput gamepad;
    /** Clavier : les touches qu'un écran ne prend pas déplacent le cadre de la manette et cliquent (jeu sans souris). */
    private fr.astratime.lucky.input.KeyboardNavigation keyboard;

    /** Les emplacements de sauvegarde. */
    private SaveSlots slots;
    /** Emplacement de la partie chargée ({@link #profile}). */
    private int slot;
    /** Collection, deck et pièces du joueur, gardés d'une partie à l'autre (ceux de l'emplacement {@link #slot}). */
    private PlayerProfile profile;
    /** Boutique qui a lancé le jeu (Steam) : ses succès suivent ceux du jeu. */
    private StorePlatform storePlatform = StorePlatform.NONE;
    /** Messages à dire au lancement, déjà traduits (voir {@link #takeNotice()}). */
    private final List<String> notices = new ArrayList<>();
    /** Message sur la sauvegarde de la partie chargée (refusée ou reprise de sa copie), déjà traduit. */
    private String saveNotice;

    /** Jeu sans réglage du mode d'affichage (plateformes sans fenêtre, tests). */
    /** Réglages du son, pour la touche N qui coupe tout le son. */
    private AudioSettings audio;

    public LuckyGame() {
        this(ScreenModeSwitcher.NONE);
    }

    /** @param screenModeSwitcher change le mode d'affichage de la fenêtre, fourni par le lanceur */
    public LuckyGame(ScreenModeSwitcher screenModeSwitcher) {
        this.screenModeSwitcher = screenModeSwitcher;
    }

    /**
     * Appelé une fois par libGDX au lancement de l'application.
     * Crée le SpriteBatch partagé et affiche l'écran d'accueil.
     */
    @Override
    public void create() {
        // Contrôle d'intégrité AVANT de poser la couche de lecture : on compare
        // les octets bruts livrés au manifeste embarqué (build -Pobfuscate).
        int tampered = fr.astratime.lucky.security.AssetIntegrity.check();
        // Posé avant toute lecture d'asset : rétablit à la volée les fichiers
        // brouillés du build livré, transparent si les assets sont en clair (dev).
        fr.astratime.lucky.security.ObfuscatedFiles.install();
        batch = new SpriteBatch();
        fr.astratime.lucky.settings.VisualSettings visual = new fr.astratime.lucky.settings.VisualSettings();
        gamepad = new fr.astratime.lucky.input.GamepadInput(visual::isGamepadEnabled);
        keyboard = new fr.astratime.lucky.input.KeyboardNavigation(gamepad);
        assets = new SharedAssets();
        Lang.load();
        if (tampered > 0) {
            notices.add(Lang.f("Attention : {0} fichier(s) du jeu ont été modifiés ou remplacés. "
                + "Si tu n'as rien fait exprès, réinstalle le jeu : une version trafiquée peut "
                + "mal fonctionner.", tampered));
        }
        slots = GdxProfileStorage.slots();
        if (CrashReport.takePending(CrashReport.DEFAULT_FILE)) {
            notices.add(Lang.f("Le jeu a planté la dernière fois. Désolé ! Le rapport est ici : {0}. "
                + "Envoie-le avec ton signalement du bug, il aide à le corriger.", CrashReport.DEFAULT_FILE));
        }
        // La dernière partie jouée est chargée tout de suite (l'emplacement 1 s'il n'y en a aucune) :
        // « Continuer partie » la reprend, « Nouvelle partie » en ouvre une autre.
        int last = slots.lastUsed();
        load(last == 0 ? 1 : last, false);

        setScreen(new MenuScreen(this, true));
    }

    /**
     * Charge la partie de l'emplacement {@code newSlot} (rien à faire si c'est déjà
     * elle) et la note comme la dernière jouée. Le mode ADMIN reste tel qu'il était.
     *
     * @param newSlot l'emplacement, de 1 à {@link SaveSlots#COUNT}
     */
    public void continueSlot(int newSlot) {
        if (newSlot != slot) load(newSlot, false);
        slots.setLastUsed(slot);
    }

    /**
     * Efface la partie de l'emplacement {@code newSlot} et y commence une nouvelle
     * partie, enregistrée tout de suite (l'emplacement est pris), notée comme la dernière jouée.
     */
    public void newGame(int newSlot) {
        slots.erase(newSlot);
        load(newSlot, true);
        profile.save();
        slots.setLastUsed(slot);
    }

    /** @return les ressources communes à tous les écrans (à ne jamais libérer depuis un écran). */
    public SharedAssets getAssets() {
        return assets;
    }

    /** @return les emplacements de sauvegarde. */
    public SaveSlots getSlots() {
        return slots;
    }

    /** @return l'emplacement de la partie chargée. */
    public int getSlot() {
        return slot;
    }

    /** Charge la partie de l'emplacement {@code newSlot} ; {@code fresh} : une partie neuve, sans l'ancien profil. */
    private void load(int newSlot, boolean fresh) {
        boolean admin = profile != null && profile.isAdmin();
        SecureProfileStorage storage = fresh
            ? new SecureProfileStorage(slots.file(newSlot), Map::of, () -> { })
            : GdxProfileStorage.open(slots, newSlot);
        slot    = newSlot;
        profile = new PlayerProfile(storage, CardLoader.loadStartingCollection(),
            CardLoader.loadStarterDeckCopies());
        saveNotice = null;
        if (storage.isRejected()) {
            saveNotice = Lang.t("Ta sauvegarde a été modifiée en dehors du jeu, ou abîmée, et sa copie de secours aussi. "
                + "Je ne peux pas les reprendre : ta partie repart de zéro. L'ancien fichier est gardé à côté, "
                + "en .refuse.");
        } else if (storage.isRestoredFromBackup()) {
            saveNotice = Lang.t("Ta sauvegarde a été modifiée en dehors du jeu, ou abîmée. J'ai repris sa copie de "
                + "secours : tes tout derniers progrès sont peut-être perdus.");
        }
        // Mode ADMIN : toutes les cartes à collectionner (celles des coffres, le profil les connaît déjà).
        List<String> catalog = new ArrayList<>(CardLoader.loadStartingCollection().keySet());
        catalog.addAll(CardLoader.loadBoutique().keySet());
        catalog.addAll(EndlessRewards.cardIds()); // cartes des paliers du mode sans fin
        profile.setCatalog(catalog);
        List<Card> all = CardLoader.loadAll();
        profile.setUpgradable(all.stream().filter(Card::isUpgradable).map(Card::getId).toList());
        // Les cartes des archétypes pas encore vendues : le mode ADMIN les donne, en attendant les donjons des futurs lieux.
        profile.setAdminOnlyCards(all.stream().filter(card -> card.getArchetype() != null).map(Card::getId).toList());
        profile.setAdmin(admin);
        // Succès Steam : ceux déjà atteints dans cette partie (anciennes parties comprises), puis les suivants.
        for (Achievement achievement : Achievement.values()) {
            if (profile.isUnlocked(achievement)) storePlatform.unlock(achievement.name());
        }
        profile.setAchievementListener(achievement -> storePlatform.unlock(achievement.name()));
    }

    /**
     * Pose la boutique qui a lancé le jeu (Steam), à appeler avant la création du jeu.
     * Sans appel, le jeu tourne sans boutique ({@link StorePlatform#NONE}).
     */
    public void setStorePlatform(StorePlatform platform) {
        storePlatform = platform != null ? platform : StorePlatform.NONE;
    }

    /** @return la boutique qui a lancé le jeu ({@link StorePlatform#NONE} hors de Steam). */
    public StorePlatform getStorePlatform() {
        return storePlatform;
    }

    /**
     * @return le prochain message que le Croupier dit au lancement (sauvegarde refusée
     *         ou reprise depuis la copie de secours, plantage du lancement d'avant),
     *         traduit ; {@code null} s'il n'y en a plus (chacun n'est dit qu'une fois)
     */
    public String takeNotice() {
        if (saveNotice != null) {
            String notice = saveNotice;
            saveNotice = null;
            return notice;
        }
        return notices.isEmpty() ? null : notices.remove(0);
    }

    /**
     * Lit la manette (qui agit sur l'écran actif comme la souris), délègue le rendu à
     * l'écran actif (voir {@link Game#render()}), puis encadre l'élément choisi à la manette
     * ou au clavier. La couche clavier est remise derrière l'écran s'il a changé de processeur.
     */
    @Override
    public void render() {
        storePlatform.update();
        if (keyboard != null) keyboard.install();
        if (gamepad != null) gamepad.update(com.badlogic.gdx.Gdx.graphics.getDeltaTime());
        // N coupe ou remet tout le son, sur tous les écrans (même place en AZERTY et QWERTY ; 2026-12-02)
        if (com.badlogic.gdx.Gdx.input.isKeyJustPressed(com.badlogic.gdx.Input.Keys.N)) {
            if (audio == null) audio = new AudioSettings();
            audio.toggleMuted();
        }
        super.render();
        if (keyboard != null) keyboard.install();
        if (gamepad != null) gamepad.draw();
    }

    /**
     * Libère l'écran actif puis le SpriteBatch partagé. {@link Game#dispose()}
     * se contente d'appeler {@code hide()} sur l'écran actif : ses ressources
     * (textures, polices, sons) doivent être libérées explicitement.
     */
    @Override
    public void dispose() {
        Screen current = getScreen();
        super.dispose();
        if (current != null) current.dispose();
        assets.dispose();
        batch.dispose();
        if (gamepad != null) gamepad.dispose();
        storePlatform.dispose();
    }

    /**
     * La fenêtre du jeu est quittée ({@code focused} faux : réduite, ou une autre fenêtre active)
     * ou retrouvée (Astra, 2026-12-02). Quittée : un combat se met en pause, et le son se coupe
     * (sauf si l'option Audio le garde). Appelé par le lanceur, sur le fil du jeu.
     */
    public void onWindowFocus(boolean focused) {
        AudioSettings.setInBackground(!focused);
        if (!focused && getScreen() instanceof GameScreen combat) combat.pauseForLostFocus();
    }

    /** Passe la fenêtre du jeu en mode {@code mode} (choisi dans les options). */
    public void applyScreenMode(ScreenMode mode) {
        screenModeSwitcher.apply(mode);
    }

    /** @return la collection, le deck et les pièces du joueur. */
    public PlayerProfile getProfile() {
        return profile;
    }

    /** @return le SpriteBatch partagé, à utiliser par tous les écrans plutôt que d'en recréer un. */
    public SpriteBatch getBatch() {
        return this.batch;
    }
}
