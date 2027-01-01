package fr.astratime.lucky.views;

import fr.astratime.lucky.controllers.GameController;
import fr.astratime.lucky.controllers.PreparationResolver;
import fr.astratime.lucky.entities.LifeDrain;
import fr.astratime.lucky.entities.RankBonus;
import fr.astratime.lucky.entities.BonusGame;
import fr.astratime.lucky.entities.Combo;
import fr.astratime.lucky.entities.Enemy;
import fr.astratime.lucky.entities.GainFormula;
import fr.astratime.lucky.entities.EnemyMaluses;
import fr.astratime.lucky.entities.LastingEffects;
import fr.astratime.lucky.entities.ReelGauges;
import fr.astratime.lucky.entities.actions.SpectreAction;
import fr.astratime.lucky.entities.SpinEconomy;
import fr.astratime.lucky.entities.Symbol;
import fr.astratime.lucky.entities.context.CombatContext;
import fr.astratime.lucky.entities.effects.CorruptionEffect;
import fr.astratime.lucky.entities.enemy.EnemyKind;
import fr.astratime.lucky.entities.enemy.EnemySymbol;
import fr.astratime.lucky.entities.exploration.DungeonRun;
import fr.astratime.lucky.entities.exploration.PlaceRule;
import fr.astratime.lucky.entities.tower.EndlessRun;
import fr.astratime.lucky.i18n.Lang;
import fr.astratime.lucky.progress.PlayerProfile;
import fr.astratime.lucky.progress.CoinRewards;
import fr.astratime.lucky.progress.Money;
import fr.astratime.lucky.progress.Rank;

import java.util.List;
import java.util.Locale;

/**
 * Le lexique des règles (Options > Jeu, et menu pause) : chaque mot du jeu
 * expliqué en une ou deux phrases, rangé par thème. Les textes sont relus à
 * chaque ouverture (la langue a pu changer) et prennent leurs valeurs dans le
 * code quand elles y sont (plafonds des jauges, Mise, combinaisons...), pour
 * rester justes si une règle change.
 */
public final class Lexicon {

    /** Un mot et son explication (déjà traduits). */
    public record Term(String name, String description) { }

    /** Un thème du lexique : son nom (onglet) et ses mots, dans l'ordre. */
    public record Category(String title, List<Term> terms) { }

    private Lexicon() { }

    /** @return les thèmes du lexique, dans la langue du moment. */
    public static List<Category> categories() {
        return List.of(spin(), cards(), suits(), enemies(), progress(), keyboard());
    }

    private static Term term(String name, String description) {
        return new Term(name, description);
    }

    /** @return {@code value} sans « ,0 » inutile, au séparateur décimal de la langue (ex : « 4,5 »). */
    private static String number(float value) {
        String text = value == Math.rint(value) ? String.valueOf((int) value) : String.valueOf(value);
        return Lang.decimal(text);
    }

    /** @return le nom d'une combinaison tel que l'écran de combat l'affiche, en minuscules (ex : « Brelan »). */
    private static String comboName(Combo combo) {
        String name = combo.getDisplayName().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private static Category spin() {
        int inTen = Math.round(BonusGame.TRIGGER_CHANCE * 10f);
        int inTenTower = Math.round(BonusGame.TOWER_TRIGGER_CHANCE * 10f);
        SpinEconomy.Stake[] stakes = SpinEconomy.Stake.values();
        SpinEconomy.Stake low = stakes[1], medium = stakes[2], high = stakes[stakes.length - 1];
        return new Category(Lang.t("Le tirage"), List.of(
            term(Lang.t("Tirage"), Lang.t("Un lancer de la machine. Chaque symbole sorti attaque, protège ou rapporte des gains.")),
            term(Lang.t("Prix du tirage"), Lang.t("Ce que coûte un tirage, en gains. Il grandit avec le lieu. "
                + "Beaucoup d'effets se comptent en tirages.")),
            term(Lang.t("Gains"), Lang.t("L'argent du combat. Il paie les tirages, la Mise et l'échoppe. "
                + "En Exploration, il devient des pièces une fois le roi battu.")),
            term(Lang.t("Gains de la machine"), Lang.f("Chaque source paie sa valeur en tirages : symbole de gains "
                + "(Couronne {0}), Paire {1}, Bingo {2} à {3}, Jeu bonus bien plus. Puis tout est multiplié par ton rang, "
                + "ton Prestige, tes cartes, les combinaisons et la carte Bingo. La cagnotte ne l'est jamais.",
                Lang.decimal(String.valueOf(SpinEconomy.SYMBOL_TABLE)), Lang.decimal(String.valueOf(SpinEconomy.PAIR_SPINS)),
                Symbol.Rarity.values()[0].jackpotSpins, Symbol.Rarity.values()[Symbol.Rarity.values().length - 1].jackpotSpins)),
            term(Lang.t("Paire de symboles"), Lang.f("Deux symboles pareils sur les rouleaux : {0} tirages de gains.",
                Lang.decimal(String.valueOf(SpinEconomy.PAIR_SPINS)))),
            term(Lang.t("Bingo"), Lang.f("Trois symboles pareils : de {0} à {1} tirages de gains selon le symbole. "
                + "Il peut ouvrir un Jeu bonus.", Symbol.Rarity.values()[0].jackpotSpins,
                Symbol.Rarity.values()[Symbol.Rarity.values().length - 1].jackpotSpins)),
            term(Lang.t("Mise"), Lang.f("Avant de lancer : {0}, {1} ou {2} % de tes gains vont dans la cagnotte. "
                + "Attaque et défense x{3}, x{4} ou x{5}. Elle reste d'un tour à l'autre.",
                low.percent, medium.percent, high.percent, low.powerText(), medium.powerText(), high.powerText())),
            term(Lang.t("Cagnotte"), Lang.t("Tes Mises s'y accumulent. Le prochain Jeu bonus la joue, "
                + "puis elle repart de 0. Chaque lieu a la sienne.")),
            term(Lang.t("Jeu bonus"), Lang.f("Après un Bingo, {0} fois sur 10 ({1} en Histoire). Roue, Plinko "
                + "ou Coup de poing multiplient la cagnotte. La grille, plus rare, la paie à chaque alignement.",
                inTen, inTenTower)),
            term(Lang.t("Misables"), Lang.t("Les gains que la Mise peut prendre. Ceux de la cagnotte "
                + "ne se misent pas avant la fin de la descente.")),
            term(Lang.t("Gains actuels"), Lang.f("Les cartes qui ajoutent un % de tes gains actuels (Chope, Cocktail "
                + "des abysses…) ne comptent tes gains que jusqu'à {0} fois le prix du tirage.",
                Lang.big(SpinEconomy.CURRENT_GAINS_CAP_SPINS))),
            term(Lang.t("Endetté"), Lang.t("Tes gains sont sous 0. Attaque et bouclier des symboles -25 %.")),
            term(Lang.t("Huissier"), Lang.f("Tu dois plus de {0} tirages. Symboles -50 %, et l'ennemi joue une "
                + "carte de plus. Une Paire ou un Bingo te renfloue.", SpinEconomy.BAILIFF_SPINS)),
            term(Lang.t("Échoppe"), Lang.t("La boutique du combat, payée en gains : des cartes (Bingo, Roulette "
                + "russe, Corruption...) et des rouleaux. Le prix double à chaque achat.")),
            term(Lang.t("Vapeur"), Lang.f("Rouleau du Rapide de Minuit. Chaque tirage d'affilée où la Vapeur sort monte "
                + "sa pression : +{0} % à son coup par cran, {1} crans au plus. Un tirage sans elle la fait retomber.",
                ReelGauges.STEAM_STEP_PERCENT, ReelGauges.STEAM_MAX)),
            term(Lang.t("Flocon"), Lang.f("Rouleau du Palace des Neiges. Un bouclier dont {0} % gèlent : au début de "
                + "ton tour suivant, cette part dégèle et te revient.", ReelGauges.FROST_PERCENT)),
            term(Lang.t("Gong"), Lang.f("Rouleau du Temple du Destin. Une fois sur {0}, il étourdit un rouleau de l'ennemi : "
                + "ce rouleau ne tourne pas à son prochain tirage.", 100 / ReelGauges.GONG_STUN_PERCENT)),
            term(Lang.t("Spectre"), Lang.f("Rouleau du Manoir hanté. Une attaque qui passe à travers les murs : elle "
                + "ignore toujours au moins {0} % de la défense de l'ennemi.", SpectreAction.PIERCE_PERCENT)),
            term(Lang.t("Palier"), Lang.f("Mode sans fin : chaque boss battu, tous les {0} étages. Une montée peut repartir "
                + "juste après le plus haut palier atteint. Le premier passage de certains paliers donne une carte ou "
                + "un rouleau qu'on ne trouve nulle part ailleurs.", EndlessRun.BOSS_EVERY))));
    }

    private static Category cards() {
        return new Category(Lang.t("Les cartes"), List.of(
            term(Lang.t("Cartes par tour"), Lang.f("Tu joues {0} cartes au plus par tour. Certaines cartes en ajoutent.",
                GameController.DEFAULT_PLAY_LIMIT)),
            term(Lang.t("Deck"), Lang.f("{0} cartes, un seul exemplaire de chacune. Le même deck sert dans tous les modes.",
                PlayerProfile.DECK_SIZE)),
            term(Lang.t("Combinaison"), Lang.t("Formée par les cartes à rang jouées ce tour. Les combinaisons "
                + "s'additionnent et multiplient tout le tirage : attaque, bouclier et gains.")),
            term(Lang.t("Puissance"), Lang.t("Multiplicateur de tes coups pour ce tour. Tous les bonus d'attaque xN "
                + "s'additionnent : chacun ajoute N - 1 (combinaisons, Bingo, cartes, jauges). Seuls les malus la "
                + "multiplient. Ex : x10, x5 et x2 donnent x15.")),
            term(Lang.t("Coup de référence"), Lang.f("Un symbole d'attaque moyen ({0}) plus le bonus d'attaque de ton "
                + "rang. Le Sang, le Coffre, les Fortunes et le Coeur d'or donnent +1 de Puissance par coup de référence "
                + "(+{1} au plus chacun).", CombatContext.REFERENCE_SYMBOL, CombatContext.GAUGE_POWER_CAP)),
            term(comboName(Combo.PAIRE), Lang.f("2 cartes du même rang : x{0}.", number(Combo.PAIRE.getFactor()))),
            term(comboName(Combo.BRELAN), Lang.f("3 cartes du même rang : x{0}. Il compte aussi la Paire (x{1}).",
                number(Combo.BRELAN.getFactor()), number(Combo.BRELAN.getFactor() + Combo.PAIRE.getFactor()))),
            term(comboName(Combo.SUITE), Lang.f("3 rangs qui se suivent : x{0}. L'As va avant le 2 ou après le Roi.",
                number(Combo.SUITE.getFactor()))),
            term(comboName(Combo.COULEUR), Lang.f("3 cartes de la même suite ou du même archétype : x{0}. "
                + "Les autres cartes jouées ne l'annulent pas.", number(Combo.COULEUR.getFactor()))),
            term(comboName(Combo.CARRE), Lang.f("4 cartes du même rang : x{0}. Il compte aussi Brelan et Paire (x{1}).",
                number(Combo.CARRE.getFactor()),
                number(Combo.CARRE.getFactor() + Combo.BRELAN.getFactor() + Combo.PAIRE.getFactor()))),
            term(Lang.t("Archétype"), Lang.t("Une famille de cartes spéciales. Pour la Couleur, elle compte comme une suite.")),
            term(Lang.t("Carte « + »"), Lang.t("La version améliorée d'une carte : valeurs +50 %. "
                + "3 exemplaires se fusionnent à la Table du croupier.")),
            term(Lang.t("Carte à usure"), Lang.t("Une carte qui change pendant le combat. La Bougie fond un peu à chaque "
                + "pose, la Graine pousse à chaque tour où tu ne la joues pas, la Pile ou face double son effet une fois "
                + "sur deux et ne fait rien sinon. Tout repart à zéro au combat suivant."))));
    }

    private static Category suits() {
        return new Category(Lang.t("Les couleurs"), List.of(
            term(Lang.t("Bouclier"), Lang.t("Donné par tes symboles de défense. Il absorbe les coups de l'ennemi. "
                + "Ce qui reste à la fin de son tour va dans le Coffre.")),
            term(Lang.t("Lames"), Lang.f("Jauge de Pique. Chaque Lame donne +{0} d'attaque à tes symboles. "
                + "L'As de Pique et la Guillotine les encaissent.", PreparationResolver.BLADE_ATTACK)),
            term(Lang.t("Perçage"), Lang.t("Tes Piques font passer une part de chaque coup à travers la défense "
                + "ennemie : de 10 % (petites Piques) à 80 % (As). La meilleure compte.")),
            term(Lang.t("Sang"), Lang.f("Jauge de Coeur, jusqu'à {0} fois tes PV max. Le soin au-delà de tes PV max "
                + "s'y garde. L'As de Coeur la vide en Puissance : +1 par PV max de Sang (+{1} au plus).",
                LastingEffects.BLOOD_CAP_MAX_HP, CombatContext.GAUGE_POWER_CAP)),
            term(Lang.t("Drain de vie"), Lang.f("Tes Coeurs te soignent selon la part des PV de l'ennemi que tu lui enlèves, "
                + "rapportée à tes PV max : avec 10 % de drain, enlever 10 % de ses PV te soigne de {0} % de tes PV max. "
                + "Au plus {1} % de tes PV max par tour. Le surplus remplit le Sang.",
                LifeDrain.per10(10), LifeDrain.TURN_CAP_PERCENT)),
            term(Lang.t("Berserk"), Lang.t("As de Coeur : plus tu as perdu de vie, plus ton attaque est multipliée.")),
            term(Lang.t("Coffre"), Lang.f("Jauge de Carreau, jusqu'à {0} fois ton coup de référence ({1} au moins). Ton bouclier "
                + "inutilisé s'y garde, multiplié par tes Carreaux. L'As de Carreau le vide en Puissance : plein, +{2}.",
                LastingEffects.VAULT_CAP_REFERENCE_HITS, Lang.big(LastingEffects.MAX_VAULT), CombatContext.GAUGE_POWER_CAP)),
            term(Lang.t("Riposte"), Lang.t("Carreaux : si un symbole de défense sort et que l'ennemi attaque, "
                + "tu lui renvoies une part de ses coups, plus 20 % du Coffre.")),
            term(Lang.t("Bonne étoile"), Lang.f("Jauge de Trèfle, jusqu'à {0}. Chaque point donne 1 % de chance de "
                + "Paire en plus, et 1 % de chance qu'une Paire devienne un Bingo ({1} % au plus). Ce Bingo : attaque et "
                + "bouclier x{2}, il traverse la défense, sans Jeu bonus. L'As de Trèfle la vide pour tenter un Bingo.",
                LastingEffects.MAX_LUCKY_STAR, LastingEffects.MAX_STAR_CHANCE, LastingEffects.STAR_BINGO_POWER)),
            term(Lang.t("Gains des cartes"), Lang.f("Chaque carte du 2 au Roi, de n'importe quelle couleur, ajoute "
                + "ses % aux gains du tour : +{0} % du 2 au 5, +{1} % du 6 au 10, +{2} % pour Valet, Dame et Roi.",
                GainFormula.cardPercentText(1), GainFormula.cardPercentText(2), GainFormula.cardPercentText(3))),
            term(Lang.t("Corruption"), Lang.f("Carte de l'échoppe. Pendant quelques tours, Puissance +{0} et bouclier "
                + "des symboles x{1}. Chaque tour coûte {2} % des gains.", CorruptionEffect.FACTOR - 1,
                CorruptionEffect.FACTOR, CorruptionEffect.GAINS_PERCENT))));
    }

    private static Category enemies() {
        return new Category(Lang.t("Les ennemis"), List.of(
            term(Lang.t("Défense ennemie"), Lang.t("Elle absorbe tes coups et s'use à chaque coup. "
                + "Elle se reforme à son tour.")),
            term(Lang.t("Garde"), Lang.t("Ses PV s'arrêtent au seuil de sa phase. Il est invincible jusqu'à son tour, "
                + "où il change de phase. Le surplus n'est pas perdu : voir Brèche.")),
            term(Lang.t("Brèche"), Lang.f("Le surplus de dégâts arrêté par la Garde est gardé, jusqu'à {0} % de ses PV "
                + "max. Il le frappe juste après son changement de phase, sans lui faire passer le seuil suivant.",
                Enemy.BREACH_PERCENT)),
            term(Lang.t("Saisie"), Lang.f("Le Croupier, au début de son tour, prend {0} % de ton bonus le plus rempli "
                + "(Coffre, Lames, Sang ou Bonne étoile). Si tu as fait une combinaison et que tes jauges sont presque "
                + "vides, tes combinaisons comptent à moitié au tour suivant. Deux saisies par tour en phase 3.",
                EnemyKind.CROUPIER_SEIZE_PERCENT)),
            term(Lang.t("Règle du Croupier"), Lang.t("Au début de chacun de tes tours, le Croupier impose la règle d'un lieu de "
                + "l'Exploration, tirée au hasard (Marée, Verglas, Minuit…). Elle ne joue que ce tour-là.")),
            term(Lang.t("Phase 2 des rois"), Lang.f("Sous la moitié de ses PV, un roi prend le symbole d'un autre ennemi. "
                + "Attaques +{0} %, soins -{1} %.", EnemyKind.KING_PHASE_ATTACK_PERCENT - 100,
                100 - EnemyKind.KING_PHASE_HEAL_PERCENT)),
            term(Lang.t("Ennemi doré"), Lang.f("En Exploration, un soldat sur {0} arrive doré, entouré d'or : PV x{1} et "
                + "un rouleau de plus. Le vaincre ajoute sa version dorée au Bestiaire.", DungeonRun.GOLDEN_CHANCE,
                Enemy.GOLDEN_HP_FACTOR)),
            term(Lang.t("Créances"), Lang.f("Sur l'ennemi, {0} au plus. À chacun de ses tours, chacune lui inflige "
                + "{1} % du prix du tirage, sans tenir compte de sa défense, et te rapporte un tirage de gains.",
                EnemyMaluses.MAX_CLAIMS, EnemyMaluses.CLAIM_DAMAGE_PERCENT)),
            term(Lang.t("Lettre de change"), Lang.t("Des Créances sur toi. À chacun de ses tours, chacune te coûte "
                + "une part de tes PV max. Chaque Trèfle joué en retire une.")),
            term(Lang.t("Rien ne va plus"), Lang.t("Un de tes rouleaux est bloqué sur un symbole vide au prochain "
                + "tirage. Pas de Bingo possible.")),
            term(Lang.t("Péage"), Lang.t("Ton prochain tirage coûte plus de gains.")),
            term(Lang.t("Aspiration"), Lang.t("La Machine Originelle annonce des règles pour tes cartes. "
                + "Chaque règle non respectée lui fait aspirer un de tes rouleaux.")),
            term(Lang.t("Règle du lieu"), Lang.t("Chaque lieu de l'Exploration a sa règle (Marée, Grisou, Soif...). "
                + "Elle s'affiche dans tes effets.")),
            term(Lang.t("Wagon bondé"), Lang.f("Règle du Rapide de Minuit : tous les {0} tours, tu joues {1} carte de "
                + "moins ce tour-là.", PlaceRule.CROWDED_PERIOD, PlaceRule.CROWDED_PLAYS)),
            term(Lang.t("Pression"), Lang.f("Au Rapide de Minuit, la chaudière de l'ennemi monte d'un cran. Au bout de {0} crans, "
                + "elle explose en un gros coup. Chaque coup qui lui enlève au moins {1} % de ses PV max la fait baisser.",
                EnemySymbol.PRESSURE_MAX, Lang.decimal(String.valueOf(EnemySymbol.PRESSURE_HIT_PER_MILLE / 10.0)
                    .replaceAll("\\.0$", "")))),
            term(Lang.t("Verglas"), Lang.f("Règle du Palace des Neiges : un tour sur {0}, tes combinaisons ne donnent "
                + "que {1} % de leur Puissance. Tes gains ne changent pas.", PlaceRule.ICE_PERIOD, PlaceRule.ICE_COMBO_PERCENT)),
            term(Lang.t("Clé"), Lang.t("Au Palace des Neiges, l'ennemi ferme à clé ta plus forte carte en main : "
                + "tu ne peux pas la jouer à ton prochain tour.")),
            term(Lang.t("Gel"), Lang.t("Au Palace des Neiges, l'ennemi gèle un de tes rouleaux : au prochain tirage, "
                + "il affiche le même symbole qu'au dernier.")),
            term(Lang.t("Avalanche"), Lang.f("Au Palace des Neiges, chaque Avalanche frappe {0} % plus fort que la "
                + "précédente. Un coup qui lui enlève au moins {1} % de ses PV max la fait fondre.",
                EnemySymbol.AVALANCHE_STEP_PERCENT, EnemySymbol.AVALANCHE_HIT_PERCENT)),
            term(Lang.t("Présage"), Lang.f("Règle du Temple du Destin : chaque tour, le temple annonce un symbole de ta "
                + "machine. S'il sort à ton tirage, Puissance +{0} ce tour. Sinon, l'ennemi frappe {1} % plus fort à son tour.",
                PlaceRule.OMEN_POWER, PlaceRule.OMEN_ENEMY_PERCENT)),
            term(Lang.t("Karma"), Lang.f("Au Temple du Destin, certains ennemis comptent tes Bingos ({0} au plus) et te les "
                + "renvoient en coups. Sans Bingo à rendre, ils se protègent.", EnemySymbol.KARMA_MAX)),
            term(Lang.t("Minuit"), Lang.f("Règle du Manoir hanté : l'horloge avance d'une heure à chaque tour. Tous les "
                + "{0} tours, minuit sonne et l'ennemi joue deux tours de suite.", PlaceRule.MIDNIGHT_PERIOD)),
            term(Lang.t("Pacte de sang"), Lang.f("Au Manoir hanté, l'ennemi te prend {0} % de ton Sang et se soigne de "
                + "{1} % de ses PV max. Sans Sang à prendre, il frappe.", EnemySymbol.BLOOD_PACT_PERCENT,
                EnemySymbol.BLOOD_PACT_HEAL_PERCENT)),
            term(Lang.t("Malédiction"), Lang.t("Au Manoir hanté : à ta prochaine pioche, ta meilleure carte piochée "
                + "retourne sous ta pioche.")),
            term(Lang.t("Linceul"), Lang.f("Au Manoir hanté : la première fois qu'il tombe à 0 PV, l'ennemi se relève "
                + "avec {0} % de ses PV max. Une seule fois par combat.", EnemySymbol.SHROUD_RISE_PERCENT)),
            term(Lang.t("Fils"), Lang.t("Au Manoir hanté : au tour suivant, le marionnettiste joue pour toi ta plus "
                + "faible carte jouable.")),
            term(Lang.t("Rassemblement"), Lang.f("Dans la Guerre des Tables, l'ennemi appelle un soldat ({0} au plus). "
                + "À chacun de ses tours, chaque soldat tire. Un coup qui lui enlève au moins {1} % de ses PV max en met un à terre.",
                EnemySymbol.RALLY_MAX, EnemySymbol.RALLY_HIT_PERCENT)),
            term(Lang.t("Canon à jetons"), Lang.f("Dans la Guerre des Tables, l'ennemi charge {0} % de tes gains et tire "
                + "un gros coup, que la moitié de ton bouclier seulement arrête.", EnemySymbol.CANNON_PERCENT)),
            term(Lang.t("Espionnage"), Lang.f("Dans la Guerre des Tables, l'ennemi gagne un Bouclier par carte que tu as "
                + "jouée à ton dernier tour ({0} au plus).", EnemySymbol.SPY_MAX)),
            term(Lang.t("Contrat"), Lang.f("Dans la Guerre des Tables : si tu lui as fait moins de {0} % de ses PV max "
                + "depuis son dernier tour, l'ennemi touche sa prime et frappe {1} fois plus fort.",
                EnemySymbol.CONTRACT_PERCENT, EnemySymbol.CONTRACT_FACTOR)),
            term(Lang.t("Va-tout"), Lang.f("Dans la Guerre des Tables : ses attaques du tour x{0}, mais sa défense tombe "
                + "à 0 jusqu'à son tour suivant. Frappe-le juste après.", EnemySymbol.ALL_OUT_FACTOR)),
            term(Lang.t("Ascenseur"), Lang.f("Dans l'Ascension, le Liftier monte d'un étage. Chaque étage : ses coups et "
                + "ses Boucliers +{0} %. Un coup qui lui enlève au moins {1} % de ses PV max le renvoie en bas.",
                EnemySymbol.ELEVATOR_STEP_PERCENT, EnemySymbol.ELEVATOR_HIT_PERCENT)),
            term(Lang.t("Écho"), Lang.t("Dans l'Ascension, l'ennemi rejoue contre toi toutes les cartes de ton dernier "
                + "tour, à moitié de leur force.")),
            term(Lang.t("Vertige"), Lang.f("Dans l'Ascension, tu joues une carte de moins à ton prochain tour ({0} au "
                + "plus).", EnemySymbol.VERTIGO_MAX)),
            term(Lang.t("Pétrification"), Lang.f("Dans l'Ascension, l'ennemi se change en pierre : jusqu'à son prochain "
                + "tour, tes coups ne lui font que {0} %.", 100 - EnemySymbol.STONE_PERCENT)),
            term(Lang.t("Plan"), Lang.f("Dans l'Ascension, l'Architecte bâtit un étage de sa Tour ({0} au plus). Chaque "
                + "étage lui donne un Bouclier à chacun de ses tours. Chacun de tes Bingos en fait tomber un.",
                EnemySymbol.BLUEPRINT_MAX)),
            term(Lang.t("Éclat"), Lang.f("Dans l'Histoire, aux Éclats dispersés : l'ennemi ramasse un éclat. Au {0}e, les "
                + "éclats se rejoignent et frappent à travers ton bouclier.", EnemySymbol.SHARD_MAX)),
            term(Lang.t("Héritage"), Lang.f("Aux Éclats dispersés : l'ennemi te prend {0} % de ton bouclier, puis il frappe.",
                EnemySymbol.LEGACY_PERCENT)),
            term(Lang.t("Valse"), Lang.f("Aux Éclats dispersés : l'ennemi frappe plus fort quand tu es blessé, +1 % par % "
                + "de tes PV qui manque (+{0} % au plus).", EnemySymbol.WALTZ_MAX_PERCENT)),
            term(Lang.t("Scellé"), Lang.f("Aux Éclats dispersés : à ton prochain tour, tu joues {0} carte de moins. Tu en "
                + "joues toujours une au moins.", EnemySymbol.SEAL_PLAYS)),
            term(Lang.t("Serment"), Lang.f("Dans l'Histoire, chapitre des Pèlerins : le Pèlerin de fer gagne de la défense de base "
                + "pour tout le combat, {0} fois au plus. Frappe-le tôt.", EnemySymbol.VOW_MAX)),
            term(Lang.t("Voyance"), Lang.t("Dans l'Histoire, chapitre des Pèlerins : la Diseuse ferme ta plus forte carte en main "
                + "et frappe plus fort pour chaque carte que tu tiens.")),
            term(Lang.t("Relique"), Lang.f("Dans l'Histoire, chapitre des Pèlerins : le Porteur bénit la couleur que tu as le "
                + "plus en main. Jusqu'à {0} cartes de cette couleur sont fermées à ton prochain tour.",
                EnemySymbol.RELIC_MAX_CARDS)),
            term(Lang.t("Pèlerinage"), Lang.f("Dans l'Histoire, chapitre des Pèlerins : un pèlerin de plus suit le Prophète "
                + "({0} au plus), et chacun rend son coup {1} % plus fort. Un coup qui lui enlève au moins {2} % de ses PV "
                + "max en chasse la moitié.", EnemySymbol.PILGRIM_MAX, EnemySymbol.PILGRIM_STEP_PERCENT,
                EnemySymbol.PILGRIM_HIT_PERCENT))));
    }

    private static Category progress() {
        return new Category(Lang.t("La progression"), List.of(
            term(Lang.t("Pièces"), Lang.t("L'argent hors combat : boutique, rangs, fusion. Seule l'Exploration en "
                + "rapporte. Elles ne servent jamais en combat.")),
            term(Lang.t("Défaite"), Lang.f("En Exploration, tu gardes {0} % de tes gains en pièces, selon la part du "
                + "donjon faite.", CoinRewards.DEFEAT_KEEP_PERCENT)),
            term(Lang.t("Rang"), Lang.t("Acheté à la boutique. Plus de PV max, des symboles plus forts et un % de gains "
                + "en plus sur toute la machine. Tu choisis ton rang à la Table du croupier.")),
            term(Lang.t("Lieu de ton rang"), Lang.f("Chaque rang a son lieu d'Exploration : la Prairie sans rang, la Foire "
                + "pour l'Avare et le Parieur, le Rapide de Minuit pour le Flambeur, le Port pour l'Habitué, le Palace des "
                + "Neiges pour le Requin, les Mines pour le Gros bonnet, le Manoir hanté pour le Baron, le Casino pour le "
                + "Magnat, le Temple du Destin pour le Roi du casino et le Désert pour la Légende. Un lieu en dessous ne rapporte "
                + "que {0} % des pièces, deux lieux ou plus en dessous {1} %.",
                CoinRewards.LOWER_PLACE_PERCENT, CoinRewards.FAR_LOWER_PLACE_PERCENT)),
            term(Lang.t("Prestige"), Lang.f("Une fois tous les rangs achetés, la boutique te propose de les rendre. "
                + "Chaque niveau multiplie par {0} tes PV max, l'attaque et la défense de tes symboles, et ajoute "
                + "+{1} % de gains, jusqu'au Prestige {2}. Tes pièces et tes Lingots repartent à 0, tu gardes tout le reste. "
                + "À la Table du croupier, l'onglet Prestige te laisse jouer avec un niveau plus bas.",
                Lang.decimal(String.valueOf(RankBonus.PRESTIGE_GUARD_FACTOR)), RankBonus.PRESTIGE_PERCENT,
                PlayerProfile.prestigeNumeral(PlayerProfile.MAX_PRESTIGE))),
            term(Lang.t("Lingot"), Lang.f("Monnaie des grosses sommes : 1 Lingot vaut {0} pièces. Les articles de {1} Lingots "
                + "ou plus se paient en Lingots, les succès de cette taille sont versés en Lingots. L'onglet Banque de la "
                + "boutique change les pièces en Lingots et l'inverse, sans frais ; un achat convertit tout seul ce qui manque.",
                Money.formatCoins(Money.INGOT_VALUE), Money.INGOT_THRESHOLD / Money.INGOT_VALUE)),
            term(Lang.t("Sceau de Prestige"), Lang.t("Chaque Prestige demande un lieu vidé en Exploration difficile : "
                + "la prairie pour le Prestige I, la Fête foraine pour II, le Rapide de Minuit pour III, le Port pour IV, "
                + "le Palace des Neiges pour V, les Mines pour VI, le Manoir hanté pour VII, le Casino pour VIII, le Temple du Destin pour IX "
                + "et le Désert pour X.")),
            term(Lang.t("Plancher de Prestige"), Lang.f("Après un Prestige, tes PV max, ton attaque et ta défense ne "
                + "descendent jamais sous {0} % de ceux de la Légende du Jackpot (avant le bonus du Prestige).",
                Rank.PRESTIGE_FLOOR_PERCENT)),
            term(Lang.t("Descente"), Lang.t("Un donjon de l'Exploration joué du premier combat jusqu'au roi.")),
            term(Lang.t("Coffre de donjon"), Lang.t("Chaque donjon a un coffre : des pièces et une carte, "
                + "une fois le roi battu.")),
            term(Lang.t("Carte de roi"), Lang.f("Bats un roi d'Exploration {0} fois : sa carte se vend à la boutique, "
                + "dans une version pour toi.", PlayerProfile.KING_CARD_WINS)),
            term(Lang.t("Histoire"), Lang.t("Des chapitres qui s'ouvrent l'un après l'autre. Ils ne "
                + "rapportent pas de pièces. Quitter un chapitre le fait recommencer.")),
            term(Lang.t("Entraînement libre"), Lang.t("Choisis un ennemi déjà vaincu pour tester ton deck. "
                + "Ce combat ne rapporte rien, pas même un succès.")),
            term(Lang.t("Mode difficile"), Lang.t("Une seconde Histoire, bien plus dure, avec sa propre progression.")),
            term(Lang.t("Exploration difficile"), Lang.t("Ouverte une fois le Désert vidé. La prairie y est aussi dure "
                + "que le Désert, puis chaque lieu plus dur que le précédent. Plus de pièces, sa propre progression.")),
            term(Lang.t("Table du croupier"), Lang.t("Ton deck, ta machine, ton rang et la fusion des cartes."))));
    }

    /** Jouer sans souris (voir KeyboardNavigation) : les touches marchent sur un clavier AZERTY comme QWERTY. */
    private static Category keyboard() {
        return new Category(Lang.t("Le clavier"), List.of(
            term(Lang.t("Sans souris"), Lang.t("Tout se joue au clavier. Les flèches, ou ZQSD (AZERTY) / WASD "
                + "(QWERTY), déplacent le cadre doré d'un bouton à l'autre. Tab passe au suivant, Maj + Tab au précédent.")),
            term(Lang.t("Valider"), Lang.t("Entrée clique sur l'élément encadré. Maj + Entrée fait un clic droit "
                + "(la fiche d'une carte). Échap revient en arrière ou ouvre la pause.")),
            term(Lang.t("Défiler"), Lang.t("Page haut et Page bas font défiler les listes et les textes longs.")),
            term(Lang.t("Emplacements de cartes"), Lang.f("En combat, les emplacements de la main sont numérotés de 1 à "
                + "{0}. La touche du numéro joue la carte posée dessus, Maj + numéro ouvre sa fiche. Une carte garde sa "
                + "place quand une autre est jouée.", fr.astratime.lucky.entities.Player.MAX_HAND_SIZE)),
            term(Lang.t("Raccourcis du combat"), Lang.t("Espace ou F lance la machine, M change la Mise, B ouvre "
                + "l'échoppe, J le journal du combat, T trie la main (par enseigne, puis par valeur)."))));
    }
}
