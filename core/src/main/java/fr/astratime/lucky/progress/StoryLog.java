package fr.astratime.lucky.progress;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Journal de l'Histoire (Astra, 2026-11-29 : « il faudrait un fichier de log pour le mode histoire également ») : une
 * ligne par combat de l'Histoire (chapitres, normal ou difficile), du Croupier et du mode sans fin, écrite dans
 * {@code ~/.prefs/lucky-conquest-histoire.csv}, à côté de la sauvegarde, comme le {@linkplain DescentLog journal des
 * descentes} de l'Exploration. Il reste sur l'ordinateur : rien n'est envoyé. Le simulateur le relit
 * ({@code ./gradlew :core:simulate -Phistoire=<fichier>}) pour rejouer les mêmes combats avec le même équipement.
 *
 * <p>Le tutoriel n'y écrit rien. Le mode ADMIN y écrit (Astra, 2026-11-29 : elle teste le Croupier ainsi), avec
 * {@code admin} à {@code true}. N'échoue jamais : si le disque refuse, la ligne est perdue.
 */
public final class StoryLog {

    /** Le journal, dans le dossier de la sauvegarde. */
    public static final Path DEFAULT_FILE = CrashReport.DEFAULT_FILE.resolveSibling("lucky-conquest-histoire.csv");

    /** Modes écrits dans la colonne {@code mode}. */
    public static final String STORY = "histoire", CROUPIER = "croupier", ENDLESS = "sans_fin";

    /**
     * Colonnes, séparées par {@code ;}. Deck : {@code id:exemplaires} séparés par {@code |} ; machine : symboles
     * séparés par {@code |}. {@code enemy_hp} : PV restants de l'ennemi en % de ses PV max (0 s'il est battu).
     */
    public static final String HEADER = "date;mode;chapter;hard;floor;stage;enemy;boss;rank;prestige;won;turns;phase;"
        + "hp_start;hp;max_hp;enemy_hp;gains;deck;machine;admin";

    private StoryLog() {}

    /**
     * Un combat de l'Histoire, du Croupier ou du mode sans fin, terminé.
     *
     * @param mode     {@link #STORY}, {@link #CROUPIER} ou {@link #ENDLESS}
     * @param chapter  nom de l'énumération du chapitre ({@code Chapter.name()}), ou {@code null} hors de l'Histoire
     * @param hard     mode difficile (toujours {@code true} dans le mode sans fin)
     * @param floor    étage du mode sans fin, 0 ailleurs
     * @param stage    combat du chapitre ou de l'étage (1, 2, 3...)
     * @param enemy    nom de l'énumération de l'ennemi ({@code EnemyKind.name()})
     * @param boss     {@code true} pour le combat du boss
     * @param rank     nom de l'énumération du rang, ou {@code null} sans rang
     * @param turns    tours joués dans ce combat
     * @param phase    phase atteinte par l'ennemi (1, 2, 3)
     * @param hpStart  PV du joueur au début du combat
     * @param hp       PV du joueur à la fin du combat
     * @param enemyHp  PV restants de l'ennemi, en % de ses PV max
     * @param gains    gains à la fin du combat
     * @param deck     le deck joué (id, exemplaires)
     * @param machine  ses rouleaux (noms de l'énumération des symboles)
     * @param admin    combat joué en mode ADMIN
     */
    public record Entry(String mode, String chapter, boolean hard, int floor, int stage, String enemy, boolean boss,
                        String rank, int prestige, boolean won, int turns, int phase, int hpStart, int hp, int maxHp,
                        double enemyHp, double gains, Map<String, Integer> deck, List<String> machine,
                        boolean admin) {

        /** @return la ligne du journal. */
        String line(LocalDateTime when) {
            List<String> cards = new ArrayList<>();
            deck.forEach((id, copies) -> cards.add(id + ':' + copies));
            return String.join(";", when.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")), mode,
                chapter == null ? "" : chapter, String.valueOf(hard), String.valueOf(floor), String.valueOf(stage), enemy,
                String.valueOf(boss), rank == null ? "" : rank, String.valueOf(prestige), String.valueOf(won),
                String.valueOf(turns), String.valueOf(phase), String.valueOf(hpStart), String.valueOf(hp),
                String.valueOf(maxHp), String.format(Locale.ROOT, "%.1f", enemyHp), String.format(Locale.ROOT, "%.0f", gains),
                String.join("|", cards), String.join("|", machine), String.valueOf(admin));
        }
    }

    /** Ajoute {@code entry} à la fin de {@code file} (avec l'en-tête si le fichier est neuf). N'échoue jamais. */
    public static void append(Path file, Entry entry) {
        try {
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            StringBuilder text = new StringBuilder();
            if (!Files.exists(file)) text.append(HEADER).append('\n');
            text.append(entry.line(LocalDateTime.now())).append('\n');
            Files.writeString(file, text, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException | RuntimeException ignored) {
            // le journal n'est qu'une aide à l'équilibrage : la partie continue sans lui
        }
    }
}
