package gui;

import javafx.geometry.Insets;
import javafx.geometry.Rectangle2D;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import logic.game.GameLogic;
import logic.game.Item;
import logic.pokemon.Pokemon;
import logic.pokemon.PokemonSpecies;
import logic.pokemon.Stage;
import logic.pokemon.TargetMode;
import sharedobject.ResourceLoader;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * Right-hand panel in the same style as the team select screen: cream boxes with a slate-blue frame
 * on a navy background, and team cards in the colour of each Pokemon's type,
 * a segmented lives bar, the team shop with key labels [1] [2] [3], a card for the selected
 * Pokemon (portrait, type badge, stats, evolve button, target buttons) and START WAVE [SPACE].
 */
public class Hud extends VBox {

    /** Inside of a box (cream). */
    static final String CARD = TeamSelect.CREAM;
    /** Slate-blue frame of a box, like the team select side panel. */
    static final String BORDER = TeamSelect.SLATE;
    /** Dark outline around the frame. */
    static final String OUTLINE = TeamSelect.DARK;
    /** Main text colour on cream. */
    static final String INK = "#383840";
    /** Grey second text colour on cream. */
    static final String SOFT = "#7880a0";
    static final String GOLD = "#ffcb05";
    /** Coins and costs: orange that reads on cream. */
    static final String MONEY = "#d06810";
    static final String ORANGE = "#f57c1f";
    /** A window: dark outline, red frame, cream inside, rounded corners. */
    static final String FRAME = "-fx-background-color: " + OUTLINE + ", " + BORDER + ", " + CARD + ";"
            + "-fx-background-insets: 0, 2, 5; -fx-background-radius: 10, 9, 5;";
    private static final String FONT = "-fx-font-family: 'Consolas'; -fx-font-weight: bold;";
    private static final int LIFE_SEGMENTS = 10;

    private final Label wave = text("WAVE 0", 16, INK);
    private final Label coins = text("0", 15, MONEY);
    private final Label lives = text("100", 12, INK);
    private final List<Region> lifeSegments = new ArrayList<>();
    private final ToggleGroup shop = new ToggleGroup();
    private final List<ToggleButton> shopCards = new ArrayList<>();

    private final VBox selectedCard = new VBox(6);
    private final StackPane portrait = new StackPane();
    private final Label selName = text("", 14, INK);
    private final Label selType = text("", 10, "white");
    private final Label selMove = text("", 11, "#c03028");
    private final Label selStats = text("", 11, SOFT);
    private final HBox stagePips = new HBox(3);
    private final Label hint = text("\u25B6 CLICK A POKEMON", 11, SOFT);
    private final Button evolve = new Button("EVOLVE");
    /** One button per form when the line splits (Mega X / Mega Y, the eight Eevee forms). */
    private final TilePane evolveChoices = new TilePane(4, 4);
    private String choicesFor;
    private IntConsumer onEvolveOption = i -> { };
    /** Which next form the single evolve button shows a picture of (rebuilt only when it changes). */
    private String evolveIconFor;
    private final ToggleGroup targets = new ToggleGroup();
    private final Button startWave = new Button("START [SPACE]");
    private final Button menu = new Button("MENU");
    /** Game speed x1 / x2 / x3. */
    private final Button speed = new Button("\u25B6 x1");
    /** Sells the selected Pokemon. */
    private final Button sell = new Button("SELL");
    /** Poke Mart: one button per item, and a label for the seconds left on it. */
    private final Map<Item, Button> itemButtons = new EnumMap<>(Item.class);
    private final Map<Item, Label> itemTimers = new EnumMap<>(Item.class);
    private Consumer<Item> onBuyItem = i -> { };
    private Consumer<TargetMode> onTargetMode = m -> { };
    private boolean refreshing;
    private Pokemon lastSelected;

    public Hud(GameLogic game) {
        setPrefWidth(GameScreen.HUD_WIDTH);
        setMinWidth(GameScreen.HUD_WIDTH);
        setSpacing(6);
        setPadding(new Insets(8));
        setMaxHeight(GameScreen.HEIGHT);
        setStyle(TeamSelect.stripes());

        getChildren().addAll(statsCard(), header("TEAM"), shopBox(game), header("SELECTED"), selectedCard());
        Region grow = new Region();
        VBox.setVgrow(grow, Priority.ALWAYS);
        styleButton(startWave, BORDER, 12);
        styleButton(speed, "#5c6bc0", 11);
        styleButton(menu, "#8d6e63", 11);
        speed.setMinWidth(54);
        speed.setTooltip(new Tooltip("Game speed x1 / x2 / x3 [F]"));
        startWave.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(startWave, Priority.ALWAYS);
        getChildren().addAll(grow, martBox(), new HBox(6, startWave, speed, menu));
    }

    // ---------- building blocks ----------

    private Node statsCard() {
        HBox top = new HBox(6, wave, spacer(), coinIcon(20), coins);
        top.setAlignment(Pos.CENTER_LEFT);

        HBox bar = new HBox(2);
        for (int i = 0; i < LIFE_SEGMENTS; i++) {
            Region seg = new Region();
            seg.setPrefSize(15, 10);
            lifeSegments.add(seg);
            bar.getChildren().add(seg);
        }
        HBox lifeRow = new HBox(6, text("HP", 11, MONEY), bar, lives);
        lifeRow.setAlignment(Pos.CENTER_LEFT);
        return card(new VBox(6, top, lifeRow));
    }

    private Node shopBox(GameLogic game) {
        VBox box = new VBox(4);
        int key = 1;
        for (PokemonSpecies s : game.getTeam()) {
            ImageView icon = sprite(s.getSpriteKey(), 30);
            // Same look as the team select cards: the card is the colour of the Pokemon's type.
            String ink = TeamSelect.textColorOn(s.getColor());
            Label keyTag = text(String.valueOf(key++), 10, "white");
            keyTag.setStyle(keyTag.getStyle() + "-fx-background-color: " + OUTLINE
                    + "; -fx-background-radius: 3; -fx-padding: 0 4 0 4;");
            Label name = text(s.getDisplayName().toUpperCase(), 12, ink);
            Label type = typeBadge(s);
            Label cost = text(s.getCost() + "", 12, ink);
            HBox row = new HBox(6, keyTag, TeamSelect.roleBadge(s.getRole(), 20), icon, new VBox(2, name, type),
                    spacer(), coinIcon(14), cost);
            row.setAlignment(Pos.CENTER_LEFT);

            ToggleButton b = new ToggleButton();
            UiFx.pressable(b);
            b.setGraphic(row);
            b.setUserData(s);
            b.setToggleGroup(shop);
            b.setMaxWidth(Double.MAX_VALUE);
            b.selectedProperty().addListener((o, was, now) -> styleShopCard(b));
            styleShopCard(b);
            shopCards.add(b);
            box.getChildren().add(b);
        }
        return box;
    }

    /** The Poke Mart: one button per item (X Attack, X Speed, X HP), each with its price and time left. */
    private Node martBox() {
        HBox row = new HBox(6);
        for (Item item : Item.values()) {
            Label name = text(item.getDisplayName().toUpperCase(), 9, "white");
            Label time = text("", 9, "#fff59d");
            itemTimers.put(item, time);
            HBox price = new HBox(2, coinIcon(10), text(String.valueOf(item.getCost()), 9, "white"), time);
            price.setAlignment(Pos.CENTER_LEFT);
            HBox content = new HBox(3, bottle(item), new VBox(1, name, price));
            content.setAlignment(Pos.CENTER_LEFT);
            Button b = new Button();
            b.setGraphic(content);
            b.setMaxWidth(Double.MAX_VALUE);
            b.setPrefWidth(1);  // all three share the row equally,
            b.setMinWidth(0);   // whatever their timers say
            HBox.setHgrow(b, Priority.ALWAYS);
            b.setTooltip(new Tooltip(item.getDescription() + " (" + item.getCost() + " coins)"));
            styleButton(b, item.getColor(), 10, 4);
            b.setOnAction(e -> onBuyItem.accept(item));
            itemButtons.put(item, b);
            row.getChildren().add(b);
        }
        Label title = text("POK\u00C9 MART", 10, "white");
        title.setStyle(title.getStyle() + "-fx-background-color: #1e4fa3; -fx-background-radius: 3;"
                + " -fx-padding: 1 6 1 6;");
        return new VBox(3, title, row);
    }

    /** A little FireRed-style item bottle: dark outline, white cap, a label in the item's colour. */
    static Node bottle(Item item) {
        javafx.scene.canvas.Canvas c = new javafx.scene.canvas.Canvas(16, 22);
        javafx.scene.canvas.GraphicsContext g = c.getGraphicsContext2D();
        g.setFill(Color.web(OUTLINE));
        g.fillRect(5, 0, 6, 5);
        g.fillRoundRect(1, 4, 14, 18, 5, 5);
        g.setFill(Color.web("#f5f5f5"));
        g.fillRect(6, 1, 4, 3);
        g.fillRoundRect(2, 5, 12, 16, 4, 4);
        g.setFill(Color.web(item.getColor()));
        g.fillRect(2, 10, 12, 7);
        g.setFill(Color.WHITE);
        g.setFont(javafx.scene.text.Font.font("Arial", javafx.scene.text.FontWeight.BOLD, 7));
        g.fillText("X", 5.5, 16);
        return c;
    }

    private Node selectedCard() {
        portrait.setPrefSize(46, 46);
        portrait.setMinSize(46, 46);
        VBox nameBox = new VBox(4, selName, selType, stagePips);
        HBox top = new HBox(8, portrait, nameBox);
        top.setAlignment(Pos.CENTER_LEFT);

        styleButton(evolve, ORANGE, 12);
        evolve.setMaxWidth(Double.MAX_VALUE);
        evolve.setWrapText(true);

        TilePane modes = new TilePane(4, 4);
        modes.setPrefColumns(2);
        for (TargetMode m : TargetMode.values()) {
            ToggleButton t = new ToggleButton(m.name());
            UiFx.pressable(t);
            t.setUserData(m);
            t.setToggleGroup(targets);
            t.setPrefWidth(94);
            t.selectedProperty().addListener((o, was, now) -> styleTarget(t));
            styleTarget(t);
            modes.getChildren().add(t);
        }
        targets.selectedToggleProperty().addListener((o, was, now) -> {
            if (refreshing) {
                return;
            }
            if (now == null) {
                // A target mode is always chosen: clicking the active one keeps it.
                targets.selectToggle(was);
            } else {
                onTargetMode.accept((TargetMode) now.getUserData());
            }
        });

        selectedCard.setSpacing(4);
        evolveChoices.setPrefColumns(2);
        styleButton(sell, "#8d6e63", 10, 3);
        sell.setTooltip(new Tooltip("Sell for " + Pokemon.SELL_PERCENT + "% of what you paid [S]"));
        HBox targetRow = new HBox(6, text("TARGET", 10, SOFT), spacer(), sell);
        targetRow.setAlignment(Pos.CENTER_LEFT);
        selectedCard.getChildren().addAll(top, selMove, selStats, evolve, evolveChoices, targetRow, modes);
        VBox wrap = new VBox(hint, selectedCard);
        return card(wrap);
    }

    // ---------- refresh ----------

    /** Refreshes the numbers and buttons from the game state. */
    public void refresh(GameLogic game, Pokemon selected) {
        refreshing = true;
        wave.setText("WAVE " + game.getWave());
        coins.setText(String.valueOf(game.getCoins()));
        lives.setText(String.valueOf(game.getLives()));
        int filled = (int) Math.ceil(game.getLives() * LIFE_SEGMENTS / (double) GameLogic.START_LIVES);
        String barColor = game.getLives() > 50 ? "#48d058" : game.getLives() > 20 ? "#f8c030" : "#f05038";
        for (int i = 0; i < LIFE_SEGMENTS; i++) {
            lifeSegments.get(i).setStyle("-fx-background-color: " + (i < filled ? barColor : "#d0d0c0") + ";");
        }
        for (ToggleButton b : shopCards) {
            b.setDisable(game.getCoins() < ((PokemonSpecies) b.getUserData()).getCost() && !b.isSelected());
        }
        startWave.setDisable(game.isGameOver());
        speed.setText("\u25B6".repeat(game.getSpeed()) + " x" + game.getSpeed());
        for (Item item : Item.values()) {
            double left = game.getItemTime(item);
            itemTimers.get(item).setText(left > 0 ? (int) Math.ceil(left) + "s" : "");
            boolean full = !item.isInstant() && left + Item.DURATION > Item.MAX_TIME;
            boolean useless = item.isInstant() && !game.hasTanks(); // X HP needs a tank on the road
            itemButtons.get(item).setDisable(game.isGameOver() || full || useless
                    || game.getCoins() < item.getCost());
        }
        startWave.setText(game.canStartWave() ? "START +" + GameLogic.coinsForWave(game.getWave() + 1) + " [SPACE]"
                : game.isPaused() ? "RESUME [SPACE]" : "PAUSE [SPACE]");

        hint.setVisible(selected == null);
        hint.setManaged(selected == null);
        if (selected != null && selected != lastSelected) {
            UiFx.popIn(selectedCard); // a newly picked Pokemon's card pops in
        }
        lastSelected = selected;
        selectedCard.setVisible(selected != null);
        selectedCard.setManaged(selected != null);
        if (selected != null) {
            showSelected(game, selected);
            sell.setText("SELL +" + selected.getSellValue());
        }
        refreshing = false;
    }

    private void showSelected(GameLogic game, Pokemon p) {
        PokemonSpecies species = PokemonSpecies.of(p);
        String key = p.getSpriteKey();
        if (!key.equals(portrait.getUserData())) {
            portrait.getChildren().setAll(sprite(key, 42));
            portrait.setUserData(key);
            portrait.setStyle("-fx-background-color: " + rgba(species.getColor(), 0.35)
                    + "; -fx-border-color: " + BORDER + "; -fx-border-width: 2; -fx-border-radius: 3; -fx-background-radius: 3;");
            selType.setText(species.getTypeName().toUpperCase());
            selType.setStyle(FONT + "-fx-font-size: 10; -fx-text-fill: white; -fx-background-color: "
                    + species.getColor() + "; -fx-padding: 0 5 0 5;");
        }
        selName.setText(p.getName().toUpperCase());
        selMove.setText("MOVE  " + p.getStage().move().toUpperCase());
        if (p instanceof logic.pokemon.TankPokemon tank) { // tanks never attack: show their health instead
            selStats.setText(tank.isDead() ? String.format("FAINTED - up in %.0fs", Math.ceil(tank.getReviveIn()))
                    : String.format("HP %d / %d   BLOCKS THE ROAD", tank.getHp(), tank.getMaxHp()));
        } else {
            selStats.setText(String.format("DMG %d  RNG %.0f  CD %.2fs", p.getDamage(), p.getRange(), p.getStage().cooldown()));
        }

        stagePips.getChildren().clear();
        for (int i = 0; i < p.getStageCount(); i++) {
            Region pip = new Region();
            pip.setPrefSize(12, 6);
            pip.setStyle("-fx-background-color: " + (i <= p.getStageIndex() ? "#48d058" : "#d0d0c0")
                    + "; -fx-border-color: " + OUTLINE + "; -fx-border-width: 1;");
            stagePips.getChildren().add(pip);
        }

        List<String> options = p.getEvolveOptionNames();
        boolean split = options.size() > 1;
        evolve.setVisible(!split);
        evolve.setManaged(!split);
        evolveChoices.setVisible(split);
        evolveChoices.setManaged(split);
        if (split) {
            showEvolveChoices(game, p, options);
        } else if (p.canEvolve()) {
            evolve.setText("EVOLVE [E]  " + p.getEvolveCost() + "\n> " + p.getNextFormName().toUpperCase());
            styleEvolveChoice(evolve, game.getCoins() >= p.getEvolveCost(), 12, 6);
            setEvolveIcon(p.getNextFormName());
        } else {
            evolve.setText("FINAL FORM");
            styleEvolveChoice(evolve, false, 12, 6);
            setEvolveIcon(null);
        }
        for (var t : targets.getToggles()) {
            if (t.getUserData() == p.getTargetMode() && !t.isSelected()) {
                targets.selectToggle(t);
            }
        }
    }

    /** Shows the next form's picture on the evolve button, so the player sees what they get. */
    private void setEvolveIcon(String formName) {
        if (java.util.Objects.equals(formName, evolveIconFor)) {
            return;
        }
        evolveIconFor = formName;
        evolve.setGraphic(formName == null ? null : formIcon(Pokemon.spriteKeyOf(formName), 34));
        evolve.setContentDisplay(ContentDisplay.LEFT);
        evolve.setGraphicTextGap(8);
    }

    /**
     * A form's picture cropped to the Pokemon itself (sprites have empty space around them),
     * scaled to fit a size x size box.
     */
    static ImageView formIcon(String key, double size) {
        ImageView v = new ImageView(ResourceLoader.getImage(key));
        Rectangle2D body = ResourceLoader.getContentBounds(key);
        if (body != null) {
            v.setViewport(body);
        }
        v.setFitWidth(size);
        v.setFitHeight(size);
        v.setPreserveRatio(true);
        v.setSmooth(false);
        return v;
    }

    /** "Mega Charizard Y" becomes "MEGA Y" so the button stays short; other names just in capitals. */
    static String shortFormName(String form) {
        String up = form.toUpperCase();
        if (up.startsWith("MEGA ") && (up.endsWith(" X") || up.endsWith(" Y"))) {
            return "MEGA " + up.charAt(up.length() - 1);
        }
        return up;
    }

    /**
     * One button per form the line can split into, each with that form's picture, its short name
     * and cost (e.g. a Charizard Y picture + "MEGA Y 300"); hovering shows the full name and move.
     */
    private void showEvolveChoices(GameLogic game, Pokemon p, List<String> options) {
        String key = System.identityHashCode(p) + ":" + options;
        boolean many = options.size() > 2;
        if (!key.equals(choicesFor)) {
            choicesFor = key;
            evolveChoices.getChildren().clear();
            // Two forms: picture + name + cost side by side. Many forms (Eevee): a 4 x 2 grid of
            // pictures with the cost under each, so the panel still fits; the name is in the tooltip.
            evolveChoices.setPrefColumns(many ? 4 : 2);
            for (int i = 0; i < options.size(); i++) {
                int option = i;
                Stage form = p.getEvolveOptions().get(i);
                String cost = String.valueOf(p.getEvolveCost(i));
                Button b = new Button(many ? cost : shortFormName(options.get(i)) + "\n" + cost);
                b.setGraphic(formIcon(Pokemon.spriteKeyOf(form.name()), many ? 30 : 26));
                b.setContentDisplay(many ? ContentDisplay.TOP : ContentDisplay.LEFT);
                b.setGraphicTextGap(many ? 1 : 4);
                b.setTooltip(new Tooltip(form.name() + "\n" + form.move() + "  (" + cost + ")"));
                b.setPrefWidth(many ? 46 : 94);
                b.setAlignment(many ? Pos.CENTER : Pos.CENTER_LEFT);
                b.setOnAction(e -> onEvolveOption.accept(option));
                b.setFocusTraversable(false); // no focus ring making the first choice look different
                b.setUserData(null);
                evolveChoices.getChildren().add(b);
            }
        }
        for (int i = 0; i < evolveChoices.getChildren().size(); i++) {
            styleEvolveChoice((Button) evolveChoices.getChildren().get(i), game.getCoins() >= p.getEvolveCost(i), 9, 3);
        }
    }

    /**
     * An evolve choice stays fully visible (picture included) even when the player can't pay
     * yet: it turns grey and can't be clicked instead of fading out.
     */
    private static void styleEvolveChoice(Button b, boolean affordable, int size, int padding) {
        if (Boolean.valueOf(affordable).equals(b.getUserData())) {
            return; // style only when it changes, not every frame
        }
        b.setUserData(affordable);
        styleButton(b, affordable ? ORANGE : "#a8a8a0", size, padding);
        b.setStyle(b.getStyle() + "-fx-opacity: 1;");
        b.setDisable(!affordable);
    }

    // ---------- styling helpers ----------

    private static Label text(String s, int size, String color) {
        Label l = new Label(s);
        l.setStyle(FONT + "-fx-font-size: " + size + "; -fx-text-fill: " + color + ";");
        return l;
    }

    private static String rgba(String hex, double alpha) {
        javafx.scene.paint.Color c = javafx.scene.paint.Color.web(hex);
        return String.format("rgba(%d,%d,%d,%.2f)", (int) (c.getRed() * 255), (int) (c.getGreen() * 255),
                (int) (c.getBlue() * 255), alpha);
    }

    private static Label header(String s) {
        Label l = text(s, 13, "white"); // sits on the navy panel, not in a box
        l.setPadding(new Insets(2, 0, -4, 2));
        return l;
    }

    private static Label typeBadge(PokemonSpecies s) {
        Label l = text(s.getTypeName().toUpperCase(), 9, "white");
        l.setStyle(l.getStyle() + "-fx-background-color: derive(" + s.getColor() + ", -30%);"
                + "-fx-background-radius: 8; -fx-padding: 0 6 0 6;");
        return l;
    }

    private static Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    private static VBox card(Node content) {
        VBox box = new VBox(content);
        box.setPadding(new Insets(8));
        box.setStyle(FRAME);
        return box;
    }

    /** The Pikachu Gold coin (sprites/coin.png) used for money everywhere in the game. */
    static ImageView coinIcon(double size) {
        ImageView v = sprite("coin", size);
        v.setSmooth(true);
        return v;
    }

    private static ImageView sprite(String key, double size) {
        Image img = ResourceLoader.getImage(key);
        ImageView v = new ImageView(img);
        v.setFitWidth(size);
        v.setFitHeight(size);
        v.setPreserveRatio(true);
        return v;
    }

    /** Thick-bordered pixel button with a hard drop shadow; darker on hover. */
    static void styleButton(Button b, String color, int size) {
        styleButton(b, color, size, 6);
    }

    /** Same, with a custom inner padding (small buttons). */
    static void styleButton(Button b, String color, int size, int padding) {
        UiFx.pressable(b);
        // A FireRed window whose inside is the button's colour; hover darkens the inside.
        String base = FONT + "-fx-font-size: " + size + "; -fx-text-fill: white; -fx-padding: " + padding + ";"
                + "-fx-background-insets: 0, 2, 4; -fx-background-radius: 6, 5, 3; -fx-cursor: hand;"
                + "-fx-effect: dropshadow(one-pass-box, rgba(0,0,0,0.35), 0, 0, 2, 2);";
        String frame = "-fx-background-color: " + OUTLINE + ", " + CARD + ", ";
        b.setStyle(base + frame + color + ";");
        b.setOnMouseEntered(e -> b.setStyle(base + frame + "derive(" + color + ", -15%);"));
        b.setOnMouseExited(e -> b.setStyle(base + frame + color + ";"));
    }

    private static void styleShopCard(ToggleButton b) {
        // Type-coloured card like on the team select screen; the one being placed gets a gold frame.
        String color = ((PokemonSpecies) b.getUserData()).getColor();
        b.setStyle("-fx-padding: 5 8 5 8; -fx-cursor: hand;"
                + "-fx-background-insets: 0, 2, 5; -fx-background-radius: 10, 9, 6;"
                + "-fx-background-color: " + OUTLINE + ", " + (b.isSelected() ? GOLD : "derive(" + color + ", 25%)")
                + ", " + (b.isSelected() ? "derive(" + color + ", 15%)" : color) + ";");
    }

    private static void styleTarget(ToggleButton t) {
        // FireRed menu cursor: the chosen mode gets a black arrow in front of it.
        String name = t.getText().replaceFirst("^\u25B6 ?", "");
        t.setText(t.isSelected() ? "\u25B6" + name : name);
        t.setStyle(FONT + "-fx-font-size: 10; -fx-cursor: hand; -fx-padding: 2 4 2 4;"
                + "-fx-text-fill: " + INK + ";"
                + "-fx-background-insets: 0, 1; -fx-background-radius: 3, 2;"
                + "-fx-background-color: " + (t.isSelected() ? ORANGE : "#c8c8b8") + ", "
                + (t.isSelected() ? "#fff0c8" : CARD) + ";");
    }

    // ---------- used by GameScreen ----------

    /** The species chosen in the shop, or null. */
    public PokemonSpecies getSelectedSpecies() {
        return shop.getSelectedToggle() == null ? null : (PokemonSpecies) shop.getSelectedToggle().getUserData();
    }

    /** Key 1, 2 or 3: picks (or un-picks) that shop slot. */
    public void toggleShopSlot(int index) {
        if (index >= 0 && index < shopCards.size() && !shopCards.get(index).isDisabled()) {
            ToggleButton b = shopCards.get(index);
            shop.selectToggle(b.isSelected() ? null : b);
        }
    }

    public void clearShopSelection() {
        shop.selectToggle(null);
    }

    /** Called with the option number when one of the split-evolution buttons is pressed. */
    public void setOnEvolveOption(IntConsumer handler) {
        this.onEvolveOption = handler;
    }

    public void setOnTargetMode(Consumer<TargetMode> handler) {
        this.onTargetMode = handler;
    }

    public Button getEvolveButton() {
        return evolve;
    }

    public Button getStartWaveButton() {
        return startWave;
    }

    /** Called with the item when a Poke Mart button is pressed. */
    public void setOnBuyItem(Consumer<Item> handler) {
        this.onBuyItem = handler;
    }

    /** Presses an item's Mart button (keyboard shortcut); does nothing while it is greyed out. */
    public void buyItemByKey(Item item) {
        itemButtons.get(item).fire();
    }

    public Button getSpeedButton() {
        return speed;
    }

    public Button getSellButton() {
        return sell;
    }

    public Button getMenuButton() {
        return menu;
    }
}
