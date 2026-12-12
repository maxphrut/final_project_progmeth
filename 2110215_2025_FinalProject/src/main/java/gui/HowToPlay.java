package gui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import logic.boss.Legendary;
import logic.game.Item;
import logic.pokemon.Role;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * The How to Play screen, in the same GBA style as the title and team select screens.
 * Four pages, picked with the tabs or the arrows:
 * <ol>
 *   <li>The battle screen: a real screenshot with numbered markers and a legend saying what each part is.</li>
 *   <li>The team select screen, marked up the same way.</li>
 *   <li>The two roles (attack and defense) and all 5 evolution lines.</li>
 *   <li>Bosses, the Poke Mart and the keys.</li>
 * </ol>
 */
public class HowToPlay extends VBox {

    /** Width the screenshots are shown at (the real screen is {@link GameScreen#WIDTH} wide). */
    private static final double SHOT_W = 740;
    private static final double LEGEND_W = 410;

    /** One numbered marker on a screenshot: a box around the part (in screen pixels) and what it is. */
    record Callout(double x, double y, double w, double h, String title, String text) {
    }

    private final StackPane content = new StackPane();
    private final List<Button> tabs = new ArrayList<>();
    private final List<Supplier<Node>> pages = new ArrayList<>();
    private final Label pageCount = new Label();
    private int page;

    public HowToPlay(Runnable onBack) {
        setPrefSize(GameScreen.WIDTH, GameScreen.HEIGHT);
        setStyle(TeamSelect.stripes());
        setPadding(new Insets(10));
        setSpacing(8);

        pages.add(this::battlePage);
        pages.add(this::teamPage);
        pages.add(this::rolesPage);
        pages.add(this::bossesPage);
        String[] names = {"1  THE BATTLE", "2  PICK YOUR TEAM", "3  ROLES & LINES", "4  BOSSES, ITEMS & KEYS"};

        HBox tabRow = new HBox(6);
        for (int i = 0; i < names.length; i++) {
            int index = i;
            Button t = new Button(names[i]);
            t.setFont(Font.font("Consolas", FontWeight.BOLD, 13));
            t.setOnAction(e -> showPage(index));
            UiFx.pressable(t);
            tabs.add(t);
            tabRow.getChildren().add(t);
        }

        content.setPadding(new Insets(10, 14, 10, 14));
        content.setStyle(TeamSelect.panel());
        VBox.setVgrow(content, Priority.ALWAYS);

        Button back = navButton("BACK", TeamSelect.SLATE, "#4a5880");
        back.setOnAction(e -> onBack.run());
        Button prev = navButton("◀ PREV", TeamSelect.RED, "#b8341c");
        prev.setOnAction(e -> showPage(Math.max(0, page - 1)));
        Button next = navButton("NEXT ▶", TeamSelect.RED, "#b8341c");
        next.setOnAction(e -> showPage(Math.min(pages.size() - 1, page + 1)));
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        pageCount.setFont(Font.font("Consolas", FontWeight.BOLD, 13));
        pageCount.setTextFill(Color.WHITE);
        pageCount.setEffect(TeamSelect.shadow("#283050", 1));
        HBox bottom = new HBox(10, back, gap, pageCount, prev, next);
        bottom.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(header(), tabRow, content, bottom);
        setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.RIGHT) {
                showPage(Math.min(pages.size() - 1, page + 1));
            } else if (e.getCode() == KeyCode.LEFT) {
                showPage(Math.max(0, page - 1));
            } else if (e.getCode() == KeyCode.ESCAPE) {
                onBack.run();
            }
        });
        setFocusTraversable(true);
        showPage(0);
    }

    /** Shows page index (0-based) and lights up its tab. */
    private void showPage(int index) {
        page = index;
        Node node = pages.get(index).get();
        content.getChildren().setAll(node);
        UiFx.popIn(node);
        for (int i = 0; i < tabs.size(); i++) {
            boolean on = i == index;
            tabs.get(i).setTextFill(on ? Color.web(TeamSelect.DARK) : Color.WHITE);
            tabs.get(i).setStyle(on ? TeamSelect.button("#ffe066", "#ffcb05") + "-fx-padding: 5 12 7 12;"
                    : TeamSelect.button(TeamSelect.SLATE, "#4a5880") + "-fx-padding: 5 12 7 12;");
        }
        pageCount.setText("PAGE " + (index + 1) + " / " + pages.size() + "   (← → keys)");
        requestFocus();
    }

    // ---------- page 1: the battle screen ----------

    private Node battlePage() {
        List<Callout> c = List.of(
                new Callout(0, 88, 282, 48, "THE ROAD",
                        "Poke Balls walk along it; each that gets through costs HP."),
                new Callout(132, 334, 98, 86, "YOUR POKEMON",
                        "Click a shop card, then the grass. It hits balls in range."),
                new Callout(128, 86, 68, 66, "DEFENSE (ON THE ROAD)",
                        "Stands ON the road and never attacks: balls stop at it."),
                new Callout(966, 6, 228, 58, "WAVE, COINS & HP",
                        "Coins come ONLY from START. HP 0 = game over."),
                new Callout(966, 72, 228, 152, "SHOP (1, 2, 3)",
                        "Your 3 Pokemon and their price. Grey = not enough coins."),
                new Callout(966, 230, 228, 222, "SELECTED POKEMON",
                        "Click a placed one: EVOLVE (E), TARGET order, SELL (S)."),
                new Callout(966, 480, 228, 56, "POKE MART",
                        "X Attack / X Speed for 20 s, X HP heals every tank."),
                new Callout(966, 538, 228, 36, "PAUSE, SPEED, MENU",
                        "SPACE: start a wave (+coins) or pause. F: speed x1-x3."));
        return annotated("/howto/battle.png", c);
    }

    // ---------- page 2: team select ----------

    private Node teamPage() {
        List<Callout> c = List.of(
                new Callout(24, 80, 40, 36, "ROLE BADGE",
                        "What it is for: Attack (hits balls) or Defense (blocks the road)."),
                new Callout(118, 90, 46, 22, "PRICE",
                        "Coins to place one. Gold = more than the usual 40."),
                new Callout(180, 76, 152, 158, "A POKEMON LINE",
                        "Shows its best form. Click to pick it (3 per team)."),
                new Callout(12, 394, 874, 170, "WHAT EVERY LEVEL DOES",
                        "Mouse over a card: how to use it + what each Lv does."),
                new Callout(738, 20, 136, 26, "SORT",
                        "Order the cards by Pokedex number or by role."),
                new Callout(912, 50, 264, 70, "YOUR TEAM",
                        "Your 3 picks. Click one again to take it out."),
                new Callout(912, 130, 264, 84, "MAP",
                        "2 maps: Pallet Meadow (town) and Cinnabar Volcano."),
                new Callout(912, 472, 264, 44, "START",
                        "Lights up once 3 Pokemon are picked."));
        return annotated("/howto/team.png", c);
    }

    /** A screenshot with numbered boxes on it and a numbered legend beside it. */
    private Node annotated(String resource, List<Callout> callouts) {
        double scale = SHOT_W / GameScreen.WIDTH;
        Pane marks = new Pane();
        StackPane shot = new StackPane();
        var url = HowToPlay.class.getResource(resource);
        if (url != null) {
            ImageView view = new ImageView(new Image(url.toExternalForm()));
            view.setFitWidth(SHOT_W);
            view.setPreserveRatio(true);
            view.setSmooth(true);
            shot.getChildren().add(view);
        }
        shot.setMaxSize(SHOT_W, GameScreen.HEIGHT * scale);
        shot.setStyle("-fx-border-color: " + TeamSelect.DARK + "; -fx-border-width: 3; -fx-border-radius: 4;");

        VBox legend = new VBox(4);
        legend.setPrefWidth(LEGEND_W);
        List<Node[]> pairs = new ArrayList<>();
        for (int i = 0; i < callouts.size(); i++) {
            Callout c = callouts.get(i);
            Rectangle box = new Rectangle(c.x() * scale, c.y() * scale, c.w() * scale, c.h() * scale);
            box.setFill(Color.TRANSPARENT);
            box.setStroke(Color.web("#ffcb05"));
            box.setStrokeWidth(2);
            box.getStrokeDashArray().setAll(6.0, 4.0);
            box.setArcWidth(8);
            box.setArcHeight(8);
            StackPane marker = number(i + 1, 11);
            marker.setLayoutX(c.x() * scale - 9);
            marker.setLayoutY(c.y() * scale - 9);
            marks.getChildren().addAll(box, marker);

            Node row = legendRow(i + 1, c.title(), c.text());
            legend.getChildren().add(row);
            pairs.add(new Node[]{row, box, marker});
        }
        marks.setPickOnBounds(false);
        shot.getChildren().add(marks);
        // hovering a legend row lights up its box on the picture
        for (Node[] p : pairs) {
            Rectangle box = (Rectangle) p[1];
            p[0].setOnMouseEntered(e -> {
                box.setStroke(Color.web(TeamSelect.RED));
                box.setStrokeWidth(4);
                box.setFill(Color.web("#ffcb05", 0.18));
                p[2].setScaleX(1.35);
                p[2].setScaleY(1.35);
            });
            p[0].setOnMouseExited(e -> {
                box.setStroke(Color.web("#ffcb05"));
                box.setStrokeWidth(2);
                box.setFill(Color.TRANSPARENT);
                p[2].setScaleX(1);
                p[2].setScaleY(1);
            });
        }
        Label tip = small("Point at a row to see where it is on the picture.", "#6878a8");
        VBox right = new VBox(4, legend, tip);
        HBox page = new HBox(14, shot, right);
        page.setAlignment(Pos.TOP_LEFT);
        return page;
    }

    private static Node legendRow(int n, String title, String text) {
        Label head = new Label(title);
        head.setFont(Font.font("Consolas", FontWeight.BOLD, 12));
        head.setTextFill(Color.web(TeamSelect.RED));
        Label body = small(text, TeamSelect.INK);
        body.setMaxWidth(LEGEND_W - 34);
        VBox words = new VBox(0, head, body);
        HBox row = new HBox(8, number(n, 10), words);
        row.setAlignment(Pos.TOP_LEFT);
        row.setPadding(new Insets(1, 4, 1, 2));
        row.setStyle("-fx-background-radius: 4;");
        row.hoverProperty().addListener((o, was, now) -> row.setStyle("-fx-background-radius: 4;"
                + (now ? "-fx-background-color: rgba(104,120,168,0.18);" : "")));
        return row;
    }

    /** A gold numbered circle with a dark rim, like the markers on the screenshots. */
    private static StackPane number(int n, double r) {
        Circle disc = new Circle(r, Color.web("#ffcb05"));
        disc.setStroke(Color.web(TeamSelect.DARK));
        disc.setStrokeWidth(2);
        Text t = new Text(String.valueOf(n));
        t.setFont(Font.font("Consolas", FontWeight.BOLD, r + 2));
        t.setFill(Color.web(TeamSelect.DARK));
        StackPane p = new StackPane(disc, t);
        p.setMinSize(2 * r, 2 * r);
        p.setMaxSize(2 * r, 2 * r);
        return p;
    }

    // ---------- page 3: roles and the 5 lines ----------

    private Node rolesPage() {
        VBox roles = new VBox(8, section("ROLES - the badge in the corner of every card"));
        roleRow(roles, Role.ATTACK, "charizard", "Charizard", "#f08030", "garchomp", "Garchomp", "#7038f8");
        roleRow(roles, Role.DEFENSE, "snorlax", "Snorlax", "#a8a878", "steelix", "Steelix", "#b8b8d0");
        Label note = small("Take at least one Defense line: it holds the balls still while your attackers "
                + "finish them. X HP in the Poke Mart heals every defender at once.", TeamSelect.INK);
        note.setMaxWidth(560);
        roles.getChildren().add(note);
        roles.setPrefWidth(600);

        VBox lines = new VBox(6, section("THE 5 LINES - pick 3"));
        for (logic.pokemon.PokemonSpecies sp : logic.pokemon.PokemonSpecies.sorted(true)) {
            Label head = new Label(sp.getLineName().toUpperCase() + "  -  " + sp.getRole().getLabel().toUpperCase()
                    + "  -  " + sp.getCost() + " coins");
            head.setFont(Font.font("Consolas", FontWeight.BOLD, 13));
            head.setTextFill(Color.web(sp.getRole().getDark()));
            Label evo = small(sp.getEvolutionLine(), TeamSelect.INK);
            evo.setMaxWidth(420);
            Label how = small(sp.getDescription(), TeamSelect.INK);
            how.setMaxWidth(420);
            HBox row = new HBox(10, TeamSelect.spriteNode(sp.getCoverSpriteKey(), sp.getCoverForm(), sp.getColor(), 46),
                    new VBox(0, head, evo, how));
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(2, 8, 2, 4));
            row.setStyle("-fx-background-color: rgba(255,255,255,0.55); -fx-background-radius: 6;");
            lines.getChildren().add(row);
        }
        return new HBox(20, roles, lines);
    }

    private static void roleRow(VBox list, Role role, String k1, String n1, String c1, String k2, String n2, String c2) {
        Label name = new Label(role.getLabel().toUpperCase());
        name.setFont(Font.font("Consolas", FontWeight.BOLD, 14));
        name.setTextFill(Color.web(role.getDark()));
        Label tip = small(role.getTip(), TeamSelect.INK);
        tip.setMaxWidth(430);
        VBox words = new VBox(1, name, tip);
        HBox.setHgrow(words, Priority.ALWAYS);
        HBox row = new HBox(10, TeamSelect.roleBadge(role, 40), words,
                TeamSelect.spriteNode(k1, n1, c1, 52), TeamSelect.spriteNode(k2, n2, c2, 52));
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(2, 8, 2, 4));
        row.setStyle("-fx-background-color: rgba(255,255,255,0.55); -fx-background-radius: 6;"
                + "-fx-border-color: " + role.getLight() + "; -fx-border-width: 0 0 0 5; -fx-border-radius: 6;");
        list.getChildren().add(row);
    }

    // ---------- page 4: bosses, items and keys ----------

    private Node bossesPage() {
        FlowPane normal = new FlowPane(5, 4);
        for (int w = 1; w <= 9; w++) {
            Legendary l = Legendary.forWave(w);
            normal.getChildren().add(bossChip(l, "WAVE " + w));
        }
        FlowPane titans = new FlowPane(6, 4);
        for (int w = Legendary.TITAN_EVERY; w <= logic.game.GameLogic.FINAL_WAVE; w += Legendary.TITAN_EVERY) {
            Legendary l = Legendary.forWave(w);
            titans.getChildren().add(bossChip(l, "WAVE " + w));
        }
        VBox bosses = new VBox(5,
                section("20 WAVES - a boss at the end of every one"),
                small("Clear wave 20 to win. Each wave ends with a legendary or mythical Pokemon "
                        + "(Pokedex order); a boss that gets through costs 15 HP.", TeamSelect.INK),
                normal,
                section("TITANS - waves 10 and 20"),
                small("The strongest forms: twice the health, and 50 HP if one gets through.", TeamSelect.INK),
                titans);
        bosses.setPrefWidth(560);
        for (Node n : bosses.getChildren()) {
            if (n instanceof Label l) {
                l.setMaxWidth(550);
            }
        }

        VBox mart = new VBox(4, section("POKE MART"));
        for (Item item : Item.values()) {
            Label line = small(item.getDisplayName() + " (" + item.getCost() + " coins) - " + item.getDescription(),
                    TeamSelect.INK);
            line.setMaxWidth(500);
            HBox row = new HBox(8, Hud.bottle(item), line);
            row.setAlignment(Pos.CENTER_LEFT);
            mart.getChildren().add(row);
        }

        GridPane keys = new GridPane();
        keys.setHgap(10);
        keys.setVgap(2);
        String[][] list = {
                {"1 2 3", "pick a Pokemon from the shop"}, {"E", "evolve the selected one"},
                {"S", "sell it (70% back)"}, {"F", "speed x1 > x2 > x3"},
                {"Q / W / H", "X Attack / X Speed / X HP"},
                {"SPACE", "start a wave (+coins) / pause"}, {"M", "sound on / off"},
                {"ESC", "cancel (or right click)"}};
        for (int i = 0; i < list.length; i++) {
            keys.add(keyCap(list[i][0]), (i % 2) * 2, i / 2);
            keys.add(small(list[i][1], TeamSelect.INK), (i % 2) * 2 + 1, i / 2);
        }
        VBox right = new VBox(6, mart, section("KEYS"), keys);
        HBox page = new HBox(18, bosses, right);
        return page;
    }

    private static Node bossChip(Legendary l, String wave) {
        Node sprite = TeamSelect.spriteNode(l.getSpriteKey(), l.getDisplayName(), l.isTitan() ? "#c8102e" : "#6878a8", 46);
        Label name = small(l.getDisplayName(), TeamSelect.INK);
        Label w = small(wave, l.isTitan() ? TeamSelect.RED : "#6878a8");
        VBox chip = new VBox(0, sprite, name, w);
        chip.setAlignment(Pos.CENTER);
        chip.setPrefWidth(l.isTitan() ? 128 : 54);
        return chip;
    }

    private static Node keyCap(String text) {
        Label k = new Label(text);
        k.setFont(Font.font("Consolas", FontWeight.BOLD, 12));
        k.setTextFill(Color.WHITE);
        k.setStyle(TeamSelect.button(TeamSelect.SLATE, "#4a5880") + "-fx-padding: 1 8 3 8;");
        return k;
    }

    // ---------- small parts ----------

    private static HBox header() {
        Text title = TeamSelect.outlinedTitle("HOW TO PLAY", 26, "#ffffff", "#8a2810");
        Label sub = new Label("everything on one screen, with pictures");
        sub.setFont(Font.font("Consolas", FontWeight.BOLD, 12));
        sub.setTextFill(Color.web("#ffe8d0"));
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox bar = new HBox(12, TeamSelect.pokeBall(14, null), title, spacer, sub);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(0, 16, 3, 14));
        bar.setMinHeight(46);
        bar.setStyle("-fx-background-color: " + TeamSelect.DARK + ", linear-gradient(to bottom, #f89060 0%, #f07040 45%, #d84820 100%);"
                + "-fx-background-insets: 0, 2 2 5 2; -fx-background-radius: 8, 6;");
        return bar;
    }

    private static Label section(String text) {
        Label l = new Label(text);
        l.setFont(Font.font("Consolas", FontWeight.BOLD, 13));
        l.setTextFill(Color.WHITE);
        l.setEffect(TeamSelect.shadow("#283050", 1));
        l.setMaxWidth(Double.MAX_VALUE);
        l.setStyle("-fx-background-color: " + TeamSelect.DARK + ", " + TeamSelect.SLATE + "; -fx-background-insets: 0, 1;"
                + "-fx-background-radius: 5, 4; -fx-padding: 2 10 2 10;");
        return l;
    }

    private static Label small(String text, String color) {
        Label l = new Label(text);
        l.setFont(Font.font("Consolas", FontWeight.BOLD, 11));
        l.setTextFill(Color.web(color));
        l.setWrapText(true);
        return l;
    }

    private static Button navButton(String text, String top, String bottom) {
        Button b = new Button(text);
        b.setFont(Font.font("Consolas", FontWeight.BOLD, 14));
        b.setTextFill(Color.WHITE);
        b.setStyle(TeamSelect.button(top, bottom) + "-fx-padding: 6 18 8 18;");
        UiFx.pressable(b);
        return b;
    }
}
