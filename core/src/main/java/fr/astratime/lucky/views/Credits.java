package fr.astratime.lucky.views;

import fr.astratime.lucky.i18n.Lang;
import fr.astratime.lucky.views.Lexicon.Category;
import fr.astratime.lucky.views.Lexicon.Term;

import java.util.List;

/**
 * Crédits du jeu (Options > Jeu > Crédits), montrés dans la fenêtre du lexique
 * ({@link LexiconOverlay}) : qui a fait le jeu, d'où viennent la musique, les sons et la
 * police, et les bibliothèques utilisées avec leur licence. Les textes complets des
 * licences sont dans le dossier {@code licences/} livré avec le jeu.
 */
public final class Credits {

    private Credits() { }

    /** @return les thèmes des crédits, dans la langue du moment */
    public static List<Category> categories() {
        return List.of(game(), sound(), libraries());
    }

    private static Category game() {
        return new Category(Lang.t("Le jeu"), List.of(
            new Term(Lang.t("Création"), "Astra"),
            new Term(Lang.t("Programmation, dessins et sons"),
                Lang.t("Astra, avec l'aide de Claude (Anthropic), un assistant d'intelligence artificielle.")),
            new Term(Lang.t("Police"),
                Lang.t("Jersey 10, Copyright 2023 The Soft Type Project Authors (github.com/scfried/soft-type-jersey), "
                    + "sous licence SIL Open Font License 1.1.")),
            new Term(Lang.t("Merci"), Lang.t("À toi d'avoir joué !"))));
    }

    private static Category sound() {
        return new Category(Lang.t("Musique et sons"), List.of(
            new Term(Lang.t("Musiques"),
                Lang.t("Musique du menu, « Boss Battle » et musiques des boss : fournies par Astra. "
                    + "Les autres musiques sont composées pour le jeu par programme.")),
            new Term(Lang.t("Sons"),
                Lang.t("Kenney (kenney.nl), packs Casino Audio et UI Audio, licence CC0. "
                    + "Les autres sons sont synthétisés pour le jeu."))));
    }

    private static Category libraries() {
        return new Category(Lang.t("Bibliothèques"), List.of(
            new Term("libGDX", Lang.f("Licence {0}.", "Apache 2.0")),
            new Term("gdx-controllers, Jamepad (SDL)", Lang.f("Licence {0}.", "Apache 2.0, zlib")),
            new Term("LWJGL 3 (GLFW, OpenAL Soft, stb)", Lang.f("Licence {0}.", "BSD 3-Clause, zlib, LGPL 2.1")),
            new Term("FreeType", "Portions of this software are copyright © The FreeType Project (www.freetype.org). "
                + "All rights reserved."),
            new Term("JLayer, JOrbis", Lang.f("Licence {0}.", "LGPL 2.1")),
            new Term("Java (Eclipse Temurin)", Lang.f("Licence {0}.", "GPL 2.0 + Classpath Exception")),
            new Term(Lang.t("Licences complètes"), Lang.t("Dans le dossier « licences » livré avec le jeu."))));
    }
}
