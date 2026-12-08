package gui;

import javafx.animation.Interpolator;
import javafx.animation.ScaleTransition;
import javafx.animation.Transition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.BlurType;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;
import logic.game.GameMap;
import logic.pokemon.Pokemon;
import logic.pokemon.Role;
import logic.pokemon.FormGuide;
import logic.pokemon.PokemonSpecies;
import logic.ultimate.Bird;
import logic.ultimate.UltimateSkill;
import sharedobject.ResourceLoader;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Before the game: pick exactly 3 evolution lines, a legendary bird and one map.
 * <p>
 * Styled like the menus of the GBA Pokemon games: a striped navy page, an orange-red header bar,
 * one party-slot card per line (final form standing on a battle platform, name, type badge and
 * price), a red "▶" cursor on the card under the mouse, and a dialog box that types out the hovered
 * line's evolutions. Picked cards glow gold and show their team number.
 */
public class TeamSelect extends HBox {

    /** Page background (navy). */
    static final String PAGE = "#2b3346";
    /** Second colour of the diagonal page stripes. */
    static final String STRIPE = "#323c56";
    /** Red of the start button, cursor arrows, team numbers and Poke Ball rims. */
    static final String RED = "#e04828";
    /** Frame of the card under the mouse. */
    static final String ORANGE = "#f08030";
    /** Slate-blue frame of every cream box. */
    static final String SLATE = "#6878a8";
    /** Cream inside of a box. */
    static final String CREAM = "#f8f8e8";
    /** Dark outline around frames. */
    static final String DARK = "#1c2230";
    /** Dark grey text on cream, with a light shadow like the GBA games. */
    static final String INK = "#404048";
    private static final String GOLD = "#ffcb05";

    /** Cards per row; the grid scrolls when there are more lines than fit. */
    private static final int COLUMNS = 5;
    private static final double CARD_W = 150;
    private static final double CARD_H = 160;
    private static final double SIDE_W = 290;
    /** Height of the guide box under the cards. */
    private static final double DIALOG_H = 168;

    /** Scroll bar in the slate style (inline styles cannot reach a scroll bar's parts). */
    private static final String CSS = """
            .scroll-pane, .scroll-pane > .viewport, .scroll-pane .corner { -fx-background-color: transparent; }
            .scroll-bar:vertical { -fx-background-color: rgba(0,0,0,0.25); -fx-background-radius: 6; }
            .scroll-bar .thumb { -fx-background-color: #1c2230, #6878a8; -fx-background-insets: 0, 2;
                -fx-background-radius: 6, 4; }
            .scroll-bar .track { -fx-background-color: transparent; }
            .scroll-bar .increment-button, .scroll-bar .decrement-button,
            .scroll-bar .increment-arrow, .scroll-bar .decrement-arrow { -fx-padding: 0; -fx-background-color: transparent; }
            """;

    private final List<PokemonSpecies> chosen = new ArrayList<>();
    private final Map<PokemonSpecies, StackPane> cards = new EnumMap<>(PokemonSpecies.class);
    private final Map<PokemonSpecies, Label> arrows = new EnumMap<>(PokemonSpecies.class);
    private final Map<PokemonSpecies, Label> badges = new EnumMap<>(PokemonSpecies.class);
    private final Map<GameMap, VBox> mapCards = new EnumMap<>(GameMap.class);
    private final HBox slots = new HBox(12);
    private final Button start = new Button();
    private final Label dialog = new Label();
    private Transition typing;
    private GameMap selectedMap = GameMap.PALLET_MEADOW;
    /** The legendary bird whose ultimate the player brings. */
    private Bird selectedBird = Bird.ARTICUNO;
    private final Map<Bird, Circle> birdRings = new EnumMap<>(Bird.class);
    private PokemonSpecies justPicked;
    /** The card grid, refilled when the sort order changes. */
    private final GridPane grid = new GridPane();
    /** How the cards are ordered: by Pokedex number (default) or by role. */
    private boolean sortByRole;
    private PokemonSpecies hovered;

    /** What happens when Start Game is pressed: the 3 Pokemon, the map and the bird. */
    @FunctionalInterface
    public interface StartHandler {
        void start(List<PokemonSpecies> team, GameMap map, Bird bird);
    }

    public TeamSelect(StartHandler onStart, Runnable onBack) {
        setPrefSize(GameScreen.WIDTH, GameScreen.HEIGHT);
        setStyle(stripes());
        setPadding(new Insets(10));
        setSpacing(10);
        getStylesheets().add("data:text/css;base64,"
                + Base64.getEncoder().encodeToString(CSS.getBytes(StandardCharsets.UTF_8)));

        getChildren().addAll(buildCardArea(), buildSidePanel(onStart, onBack));
        refresh();
    }

    // ---------- left: header bar, one card per evolution line, dialog box ----------

    private VBox buildCardArea() {
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(8));
        PokemonSpecies[] all = PokemonSpecies.values();
        for (int i = 0; i < all.length; i++) {
            cards.put(all[i], buildCard(all[i], i));
        }
        layoutCards();
        ScrollPane scroll = new ScrollPane(grid);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        VBox left = new VBox(8, buildHeader(), scroll, buildDialog());
        HBox.setHgrow(left, Priority.ALWAYS);
        return left;
    }

    /** Puts the cards into the grid in the current sort order. */
    private void layoutCards() {
        grid.getChildren().clear();
        List<PokemonSpecies> order = PokemonSpecies.sorted(sortByRole);
        for (int i = 0; i < order.size(); i++) {
            grid.add(cards.get(order.get(i)), i % COLUMNS, i / COLUMNS);
        }
    }

    private HBox buildHeader() {
        Label title = new Label("CHOOSE YOUR TEAM");
        title.setFont(Font.font("Consolas", FontWeight.BOLD, 26));
        title.setTextFill(Color.WHITE);
        title.setEffect(shadow("#8a2810", 2));

        Label count = new Label(PokemonSpecies.values().length + " LINES • SCROLL FOR MORE");
        count.setFont(Font.font("Consolas", FontWeight.BOLD, 12));
        count.setTextFill(Color.web("#ffe8d0"));
        count.setEffect(shadow("#8a2810", 1));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button sort = new Button();
        sort.setFont(Font.font("Consolas", FontWeight.BOLD, 12));
        sort.setTextFill(Color.WHITE);
        sort.setStyle(button(SLATE, "#4a5880") + "-fx-padding: 4 10 6 10;");
        Runnable label = () -> sort.setText("SORT: " + (sortByRole ? "ROLE" : "POKEDEX No."));
        label.run();
        sort.setOnAction(e -> {
            sortByRole = !sortByRole;
            label.run();
            layoutCards();
            say(sortByRole ? "Sorted by role: Attacker > Tank > Healer > Support > Weather Controller."
                    : "Sorted by Pokedex number.");
        });
        UiFx.pressable(sort);
        HBox bar = new HBox(12, pokeBall(14, null), title, spacer, count, sort);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(0, 16, 3, 14));
        bar.setMinHeight(48);
        // two-tone orange bar with a dark rim, like the summary screen header
        bar.setStyle("-fx-background-color: " + DARK + ", linear-gradient(to bottom, #f89060 0%, #f07040 45%, #d84820 100%);"
                + "-fx-background-insets: 0, 2 2 5 2; -fx-background-radius: 8, 6;");
        return bar;
    }

    private HBox buildDialog() {
        dialog.setFont(Font.font("Consolas", FontWeight.BOLD, 11));
        dialog.setTextFill(Color.web(INK));
        dialog.setEffect(shadow("#d8d8c8", 1));
        dialog.setWrapText(true);
        // tall enough for a line's whole guide: title, how to use it, and one row per level
        dialog.setMinHeight(DIALOG_H);
        dialog.setPrefHeight(DIALOG_H);
        dialog.setAlignment(Pos.TOP_LEFT);
        dialog.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(dialog, Priority.ALWAYS);

        Label more = new Label("▼");
        more.setTextFill(Color.web(RED));
        more.setFont(Font.font("Consolas", FontWeight.BOLD, 14));
        bob(more, 0);

        HBox box = new HBox(10, dialog, more);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setPadding(new Insets(8, 18, 8, 18));
        box.setStyle(panel());
        return box;
    }

    /** Types the message out letter by letter, like a text box in the games. */
    private void say(String msg) {
        if (typing != null) {
            typing.stop();
        }
        typing = new Transition() {
            {
                setCycleDuration(Duration.millis(Math.min(700, msg.length() * 12)));
                setInterpolator(Interpolator.LINEAR);
            }

            @Override
            protected void interpolate(double frac) {
                dialog.setText(msg.substring(0, (int) Math.round(frac * msg.length())));
            }
        };
        typing.play();
    }

    private String idleMessage() {
        int left = PokemonSpecies.TEAM_SIZE - chosen.size();
        return left == 0 ? "Your team is ready! Pick a bird and a map, then press START."
                : "Which Pokemon will you take? Pick " + left + " more. Every one evolves during the game.";
    }

    private StackPane buildCard(PokemonSpecies s, int index) {
        // the final form stands on a battle platform
        Ellipse platform = new Ellipse(42, 9);
        platform.setFill(Color.web("#e4dcb8"));
        platform.setStroke(Color.web("#b8ac80"));
        platform.setStrokeWidth(2);
        Node sprite = spriteNode(s.getCoverSpriteKey(), s.getCoverForm(), s.getColor(), 70);
        bob(sprite, (index % 7) * 120);
        StackPane spriteBox = new StackPane(platform, sprite);
        StackPane.setAlignment(platform, Pos.BOTTOM_CENTER);
        StackPane.setAlignment(sprite, Pos.BOTTOM_CENTER);
        StackPane.setMargin(sprite, new Insets(0, 0, 5, 0));
        spriteBox.setMinSize(CARD_W - 16, 82);
        spriteBox.setMaxSize(CARD_W - 16, 82);

        // price tag in the corner of the picture; lines above the base cost show it in gold
        Label price = new Label(String.valueOf(s.getCost()), Hud.coinIcon(12));
        price.setFont(Font.font("Consolas", FontWeight.BOLD, 11));
        price.setTextFill(Color.web(s.getCost() > Pokemon.BASE_COST ? GOLD : "white"));
        price.setStyle("-fx-background-color: " + DARK + "; -fx-background-radius: 8; -fx-padding: 1 6 1 4;");
        StackPane.setAlignment(price, Pos.TOP_RIGHT);
        spriteBox.getChildren().add(price);

        Label name = new Label(s.getLineName().toUpperCase());
        name.setFont(Font.font("Consolas", FontWeight.BOLD, 13));
        name.setTextFill(Color.web(INK));
        name.setEffect(shadow("#d8d8c8", 1));
        name.setWrapText(true);
        name.setTextAlignment(TextAlignment.CENTER);
        name.setAlignment(Pos.CENTER); // centred under the sprite, one line or two
        name.setMaxWidth(CARD_W - 14);

        Label type = new Label(s.getTypeName().toUpperCase());
        type.setFont(Font.font("Consolas", FontWeight.BOLD, 10));
        type.setTextFill(Color.web(textColorOn(s.getColor())));
        type.setStyle("-fx-background-color: " + DARK + ", " + s.getColor() + ";"
                + "-fx-background-insets: 0, 1; -fx-background-radius: 3, 2; -fx-padding: 1 8 1 8;");

        VBox content = new VBox(4, spriteBox, name, type);
        content.setAlignment(Pos.CENTER);

        Label arrow = new Label("▶");
        arrow.setTextFill(Color.web(RED));
        arrow.setFont(Font.font("Consolas", FontWeight.BOLD, 16));
        StackPane.setAlignment(arrow, Pos.TOP_LEFT);
        StackPane.setMargin(arrow, new Insets(30, 0, 0, 4)); // under the role badge
        arrows.put(s, arrow);

        Label badge = new Label();
        badge.setFont(Font.font("Consolas", FontWeight.BOLD, 13));
        badge.setTextFill(Color.WHITE);
        badge.setAlignment(Pos.CENTER);
        badge.setStyle("-fx-background-color: " + DARK + ", " + RED + "; -fx-background-insets: 0, 2;"
                + "-fx-background-radius: 13, 11; -fx-min-width: 26; -fx-min-height: 26;");
        StackPane.setAlignment(badge, Pos.TOP_LEFT);
        StackPane.setMargin(badge, new Insets(0, 0, 0, 32)); // next to the role badge
        badges.put(s, badge);

        // role badge in the top-left corner: red sword attacker, green handshake support, blue armour tank
        Node role = roleBadge(s.getRole(), 30);
        StackPane.setAlignment(role, Pos.TOP_LEFT);

        StackPane card = new StackPane(content, role, arrow, badge);
        card.setPadding(new Insets(8));
        card.setMinSize(CARD_W, CARD_H);
        card.setPrefSize(CARD_W, CARD_H);
        card.setMaxSize(CARD_W, CARD_H);

        card.setOnMouseEntered(e -> {
            hovered = s;
            scale(card, 1.05);
            styleCard(s);
            // what every level of this line does, for players who do not know the Pokemon
            say(String.join("\n", FormGuide.describe(s)));
        });
        card.setOnMouseExited(e -> {
            if (hovered == s) {
                hovered = null;
                say(idleMessage());
            }
            scale(card, 1.0);
            styleCard(s);
        });
        card.setOnMouseClicked(e -> toggle(s));
        UiFx.pressable(card);
        return card;
    }

    private void toggle(PokemonSpecies s) {
        if (chosen.contains(s)) {
            chosen.remove(s);
        } else if (chosen.size() < PokemonSpecies.TEAM_SIZE) {
            chosen.add(s);
            justPicked = s;
        } else {
            shake(cards.get(s));
        }
        refresh();
    }

    // ---------- right: team slots, bird, maps, buttons ----------

    private VBox buildSidePanel(StartHandler onStart, Runnable onBack) {
        slots.setAlignment(Pos.CENTER);

        Label birds = tab("BIRD");
        birds.setMinWidth(62);
        birds.setMaxWidth(62);
        HBox birdRow = new HBox(10);
        birdRow.setAlignment(Pos.CENTER_LEFT);
        birdRow.getChildren().add(birds);
        for (Bird b : Bird.values()) {
            birdRow.getChildren().add(buildBirdChoice(b));
        }

        // Two map cards per row
        GridPane mapRow = new GridPane();
        mapRow.setHgap(8);
        mapRow.setVgap(6);
        mapRow.setAlignment(Pos.CENTER);
        GameMap[] all = GameMap.values();
        for (int i = 0; i < all.length; i++) {
            VBox mc = buildMapCard(all[i]);
            mapCards.put(all[i], mc);
            mapRow.add(mc, i % 2, i / 2);
        }

        start.setMaxWidth(Double.MAX_VALUE);
        start.setPrefHeight(42);
        start.setFont(Font.font("Consolas", FontWeight.BOLD, 19));
        start.setTextFill(Color.WHITE);
        start.setEffect(shadow("#7a2010", 2));
        start.setStyle(button("#f88060", "#d03820"));
        start.setOnMouseEntered(e -> scale(start, 1.04));
        start.setOnMouseExited(e -> scale(start, 1.0));
        start.setOnAction(e -> onStart.start(List.copyOf(chosen), selectedMap, selectedBird));
        UiFx.pressable(start);

        Button back = new Button("BACK");
        back.setMaxWidth(Double.MAX_VALUE);
        back.setPrefHeight(32);
        back.setFont(Font.font("Consolas", FontWeight.BOLD, 15));
        back.setTextFill(Color.WHITE);
        back.setEffect(shadow("#283050", 1));
        back.setStyle(button("#8898c8", "#5868a0"));
        back.setOnAction(e -> onBack.run());
        UiFx.pressable(back);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        VBox side = new VBox(6, tab("YOUR TEAM"), slots, birdRow, tab("MAP"), mapRow, spacer, start, back);
        side.setPadding(new Insets(13));
        side.setPrefWidth(SIDE_W);
        side.setMinWidth(SIDE_W);
        side.setStyle(panel());
        return side;
    }

    /** A round window with the bird inside; the chosen one gets a gold ring. Tooltip: its move. */
    /**
     * Team colours like Pokemon GO: Articuno leads Team Mystic (blue), Zapdos Team Instinct (yellow),
     * Moltres Team Valor (red). {name, light, dark}.
     */
    /**
     * A round role badge like the bird buttons: a bright disc in the role's colour with a dark edge
     * and the white role icon on top.
     */
    static StackPane roleBadge(Role role, double size) {
        double r = size / 2;
        Circle disc = new Circle(r, new RadialGradient(0, 0, 0.4, 0.35, 0.75, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.WHITE), new Stop(0.25, Color.web(role.getLight())),
                new Stop(1, Color.web(role.getDark()))));
        disc.setStroke(Color.web(DARK));
        disc.setStrokeWidth(2);
        StackPane badge = new StackPane(disc);
        var url = TeamSelect.class.getResource("/icons/" + role.getIconKey() + ".png");
        if (url != null) {
            ImageView icon = new ImageView(new Image(url.toExternalForm(), size * 0.62, size * 0.62, true, true));
            icon.setEffect(shadow("#1c2230", 1));
            badge.getChildren().add(icon);
        }
        badge.setMaxSize(size, size);
        badge.setMouseTransparent(true);
        Tooltip.install(badge, new Tooltip(role.getLabel()));
        return badge;
    }

    static String[] team(Bird bird) {
        return switch (bird) {
            case ARTICUNO -> new String[] {"Team Mystic", "#4fc3ff", "#0b4fd6"};
            case ZAPDOS -> new String[] {"Team Instinct", "#fff35a", "#f7a400"};
            case MOLTRES -> new String[] {"Team Valor", "#ff6a4d", "#c8102e"};
        };
    }

    private StackPane buildBirdChoice(Bird bird) {
        UltimateSkill skill = bird.create();
        String[] t = team(bird);
        // a bright team-coloured disc with a light centre, like the team badges in Pokemon GO
        Circle back = new Circle(22, new RadialGradient(0, 0, 0.4, 0.35, 0.75, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.WHITE), new Stop(0.25, Color.web(t[1])), new Stop(1, Color.web(t[2]))));
        back.setStrokeWidth(4);
        birdRings.put(bird, back);
        Node sprite = spriteNode(skill.getSpriteKey(), skill.getName(), skill.getColor(), 42);
        // a thin dark outline so the bird stands out on its own team colour
        sprite.setEffect(new DropShadow(BlurType.ONE_PASS_BOX, Color.web(DARK), 4, 1.0, 0, 0));
        // darker middle of the badge, so the Pokemon is clearer than the colour around it
        Circle middle = new Circle(18, Color.web(t[2], 0.8));
        middle.setMouseTransparent(true);
        StackPane choice = new StackPane(back, middle, sprite);
        choice.setStyle("-fx-cursor: hand;");
        Tooltip.install(choice, new Tooltip(t[0] + ": " + skill.getName() + " - " + skill.getMoveName()
                + "\n" + skill.getDescription()));
        choice.setOnMouseEntered(e -> say(t[0].toUpperCase() + " - " + skill.getName().toUpperCase() + " - "
                + skill.getMoveName() + "\n" + skill.getDescription()));
        choice.setOnMouseExited(e -> say(idleMessage()));
        choice.setOnMouseClicked(e -> {
            selectedBird = bird;
            UiFx.popIn(choice);
            refresh();
        });
        UiFx.pressable(choice);
        return choice;
    }

    private VBox buildMapCard(GameMap m) {
        Canvas preview = new Canvas(100, 46);
        preview.getGraphicsContext2D().drawImage(MapRenderer.render(m), 0, 0, 100, 46);
        Label name = new Label(m.getDisplayName().toUpperCase());
        name.setTextFill(Color.WHITE);
        name.setFont(Font.font("Consolas", FontWeight.BOLD, 10));
        name.setWrapText(true);
        name.setTextAlignment(TextAlignment.CENTER);
        name.setMaxWidth(104);
        VBox card = new VBox(2, preview, name);
        Tooltip.install(card, new Tooltip(m.getDisplayName() + " - " + m.getTheme().getLabel()));
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(5));
        card.setOnMouseClicked(e -> {
            selectedMap = m;
            refresh();
        });
        card.setOnMouseEntered(e -> scale(card, 1.05));
        card.setOnMouseExited(e -> scale(card, 1.0));
        UiFx.pressable(card);
        return card;
    }

    // ---------- state ----------

    private void refresh() {
        cards.keySet().forEach(this::styleCard);
        for (Map.Entry<GameMap, VBox> e : mapCards.entrySet()) {
            boolean on = e.getKey() == selectedMap;
            e.getValue().setStyle("-fx-background-color: " + DARK + ", " + (on ? GOLD : SLATE) + ", #2f3e52;"
                    + "-fx-background-insets: 0, 2, 5; -fx-background-radius: 8, 7, 4; -fx-cursor: hand;");
        }
        for (Map.Entry<Bird, Circle> e : birdRings.entrySet()) {
            boolean on = e.getKey() == selectedBird;
            String[] t = team(e.getKey());
            Circle ring = e.getValue();
            ring.setStroke(Color.web(on ? "#ffffff" : DARK));
            ring.setEffect(on ? new DropShadow(16, Color.web(t[1])) : null);
            // the chosen team stands out: full colour and a bit bigger; the others fade back a little
            ring.getParent().setOpacity(on ? 1 : 0.85);
            ring.setScaleX(on ? 1.15 : 1);
            ring.setScaleY(on ? 1.15 : 1);
        }
        slots.getChildren().clear();
        for (int i = 0; i < PokemonSpecies.TEAM_SIZE; i++) {
            slots.getChildren().add(i < chosen.size() ? filledSlot(chosen.get(i)) : pokeBall(30, String.valueOf(i + 1)));
        }
        int left = PokemonSpecies.TEAM_SIZE - chosen.size();
        start.setText(left == 0 ? "START ▶" : "PICK " + left + " MORE");
        start.setDisable(left != 0);
        if (hovered == null) {
            say(idleMessage());
        }
    }

    /** Party-slot look: slate frame, orange under the mouse, gold with a team number when picked. */
    private void styleCard(PokemonSpecies s) {
        boolean picked = chosen.contains(s);
        boolean hot = s == hovered;
        String frame = picked ? GOLD : hot ? ORANGE : SLATE;
        StackPane card = cards.get(s);
        card.setStyle("-fx-background-color: " + DARK + ", " + frame + ", " + (picked ? "#fff4cc" : CREAM) + ";"
                + "-fx-background-insets: 0, 2, 5; -fx-background-radius: 8, 7, 4; -fx-cursor: hand;");
        card.setEffect(picked ? new DropShadow(16, Color.web(GOLD, 0.9)) : null);
        arrows.get(s).setVisible(hot && !picked);
        Label badge = badges.get(s);
        badge.setVisible(picked);
        badge.setText(picked ? String.valueOf(chosen.indexOf(s) + 1) : "");
    }

    /** A picked Pokemon sits in an opened Poke Ball: cream circle, red rim, its first form. */
    private StackPane filledSlot(PokemonSpecies s) {
        Circle back = new Circle(30, Color.web(CREAM));
        back.setStroke(Color.web(RED));
        back.setStrokeWidth(5);
        Node sprite = spriteNode(s.getSpriteKey(), s.getDisplayName(), s.getColor(), 50);
        bob(sprite, 0);
        StackPane slot = new StackPane(back, sprite);
        slot.setStyle("-fx-cursor: hand;");
        Tooltip.install(slot, new Tooltip(s.getLineName() + " - click to remove"));
        slot.setOnMouseClicked(e -> toggle(s));
        if (s == chosen.get(chosen.size() - 1) && s == justPicked) {
            UiFx.popIn(slot); // the Pokemon just picked pops into its Poke Ball
        }
        return slot;
    }

    // ---------- drawing helpers (shared with Hud, MainMenu, LoadingScreen) ----------

    /**
     * A Poke Ball drawn with shapes: red top, white bottom, black band and a white button. With a
     * label (slot number) the label sits on the button.
     */
    static StackPane pokeBall(double r, String label) {
        Circle ball = new Circle(r);
        ball.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#ef5350")), new Stop(0.5, Color.web("#d32f2f")),
                new Stop(0.5, Color.web("#f5f5f5")), new Stop(1, Color.web("#d6d6d6"))));
        ball.setStroke(Color.web("#1b1b1b"));
        ball.setStrokeWidth(Math.max(2, r * 0.09));
        Rectangle band = new Rectangle(r * 2, Math.max(2, r * 0.16), Color.web("#1b1b1b"));
        Circle ring = new Circle(r * 0.36, Color.web("#1b1b1b"));
        Circle button = new Circle(r * 0.24, Color.web("#fafafa"));
        StackPane p = new StackPane(ball, band, ring, button);
        if (label != null) {
            Label n = new Label(label);
            n.setFont(Font.font("Arial", FontWeight.BOLD, r * 0.32));
            n.setTextFill(Color.web(DARK));
            p.getChildren().add(n);
        }
        return p;
    }

    /** Big title text: fill colour with a thick outline and a hard drop shadow. */
    static Text outlinedTitle(String s, double size, String fill, String outline) {
        Text t = new Text(s);
        t.setFont(Font.font("Consolas", FontWeight.BOLD, size));
        t.setFill(Color.web(fill));
        t.setStroke(Color.web(outline));
        t.setStrokeWidth(Math.max(2, size / 16));
        t.setEffect(shadow("#101420", Math.max(2, size / 14)));
        return t;
    }

    /** Hard, unblurred text shadow down and to the right, like the GBA games' text. */
    static DropShadow shadow(String color, double offset) {
        return new DropShadow(BlurType.ONE_PASS_BOX, Color.web(color), 0, 0, offset, offset);
    }

    /** The striped navy page background. */
    static String stripes() {
        return "-fx-background-color: linear-gradient(from 0px 0px to 16px 16px, repeat, "
                + PAGE + " 0%, " + PAGE + " 50%, " + STRIPE + " 50%, " + STRIPE + " 100%);";
    }

    /** A cream text box: dark outline, light-blue and slate double frame, cream inside. */
    static String panel() {
        return "-fx-background-color: " + DARK + ", #b0c0e0, " + SLATE + ", " + CREAM + ";"
                + "-fx-background-insets: 0, 2, 4, 6; -fx-background-radius: 10, 9, 8, 5;";
    }

    /** A chunky button: dark outline, light top edge, two-tone gradient body. */
    static String button(String top, String bottom) {
        return "-fx-background-color: " + DARK + ", derive(" + top + ", 35%), linear-gradient(to bottom, "
                + top + ", " + bottom + ");"
                + "-fx-background-insets: 0, 2, 4 2 2 2; -fx-background-radius: 8, 6, 5; -fx-cursor: hand;";
    }

    /** A slate section bar with white text ("YOUR TEAM", "MAP"). */
    private static Label tab(String text) {
        Label l = new Label(text);
        l.setFont(Font.font("Consolas", FontWeight.BOLD, 14));
        l.setTextFill(Color.WHITE);
        l.setEffect(shadow("#283050", 1));
        l.setMaxWidth(Double.MAX_VALUE);
        l.setStyle("-fx-background-color: " + DARK + ", " + SLATE + "; -fx-background-insets: 0, 1;"
                + "-fx-background-radius: 5, 4; -fx-padding: 2 10 2 10;");
        return l;
    }

    /** White text on dark type colours, dark text on light ones (Electric yellow, Steel grey ...). */
    static String textColorOn(String hex) {
        Color c = Color.web(hex);
        double luminance = 0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue();
        return luminance > 0.62 ? DARK : "#ffffff";
    }

    /** The sprite if /sprites has it, otherwise a coloured circle with the first letter. */
    static Node spriteNode(String key, String name, String color, double size) {
        Image img = ResourceLoader.getImage(key);
        if (img != null) {
            ImageView view = new ImageView(img);
            javafx.geometry.Rectangle2D body = ResourceLoader.getContentBounds(key);
            if (body != null) {
                view.setViewport(body); // crop the empty space around the Pokemon
            }
            view.setFitWidth(size);
            view.setFitHeight(size);
            view.setPreserveRatio(true);
            view.setSmooth(false); // keep pixel art sharp
            return view;
        }
        Circle c = new Circle(size * 0.36, Color.web(color));
        c.setStroke(Color.WHITE);
        c.setStrokeWidth(2);
        Label letter = new Label(name.substring(0, 1));
        letter.setTextFill(Color.WHITE);
        letter.setFont(Font.font("Arial", FontWeight.BOLD, size * 0.32));
        return new StackPane(c, letter);
    }

    /** Gentle up-and-down idle motion; delayMs staggers neighbouring cards. */
    static void bob(Node node, double delayMs) {
        TranslateTransition t = new TranslateTransition(Duration.millis(900), node);
        t.setFromY(0);
        t.setToY(-5);
        t.setAutoReverse(true);
        t.setCycleCount(TranslateTransition.INDEFINITE);
        t.setInterpolator(Interpolator.EASE_BOTH);
        t.setDelay(Duration.millis(delayMs));
        t.play();
    }

    private static void scale(Node node, double to) {
        ScaleTransition s = new ScaleTransition(Duration.millis(140), node);
        s.setToX(to);
        s.setToY(to);
        s.play();
    }

    /** Small side-to-side shake when the team is already full. */
    private static void shake(Node node) {
        TranslateTransition t = new TranslateTransition(Duration.millis(50), node);
        t.setFromX(0);
        t.setByX(6);
        t.setCycleCount(6);
        t.setAutoReverse(true);
        t.play();
    }
}
