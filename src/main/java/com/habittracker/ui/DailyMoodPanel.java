package com.habittracker.ui;

import com.habittracker.dao.GoalDAO;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.time.YearMonth;
import java.util.Map;

public class DailyMoodPanel extends VBox {

    private final int year;
    private final int month;
    private final GoalDAO goalDAO = new GoalDAO();
    private final Runnable onDataChanged;

    public DailyMoodPanel(int year, int month, Runnable onDataChanged) {
        this.year = year;
        this.month = month;
        this.onDataChanged = onDataChanged;
        build();
    }

    private void build() {
        setStyle("-fx-background-color: white; -fx-background-radius: 8; " +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 6, 0, 0, 2);");
        setPadding(new Insets(0));
        setMaxWidth(Double.MAX_VALUE);

        YearMonth ym = YearMonth.of(year, month);
        int daysInMonth = ym.lengthOfMonth();
        Map<Integer, String> moods = goalDAO.getMoodsForMonth(year, month);

        // ── SECTION TITLE ─────────────────────────────────────────────────
        HBox sectionTitle = new HBox();
        sectionTitle.setPadding(new Insets(6, 10, 6, 10));
        sectionTitle.setStyle("-fx-background-color: #8E44AD;");
        Label secLbl = new Label("😊  Daily Mood Tracker");
        secLbl.setFont(Font.font("Arial", FontWeight.BOLD, 13));
        secLbl.setTextFill(Color.WHITE);
        sectionTitle.getChildren().add(secLbl);

        // ── MAIN ROW ──────────────────────────────────────────────────────
        HBox mainRow = new HBox(0);

        // Left instruction block
        VBox instrBlock = new VBox(6);
        instrBlock.setPrefWidth(200);
        instrBlock.setMinWidth(200);
        instrBlock.setPadding(new Insets(10));
        instrBlock.setStyle("-fx-background-color: #F8F9FA;");
        instrBlock.setAlignment(Pos.CENTER_LEFT);

        Label instrTitle = new Label("Daily Mood");
        instrTitle.setFont(Font.font("Arial", FontWeight.BOLD, 12));
        instrTitle.setTextFill(Color.web("#1a1a1a"));

        Label instrText = new Label("How are you feeling today? Click emoji to log mood.");
        instrText.setWrapText(true);
        instrText.setFont(Font.font("Arial", 10));
        instrText.setTextFill(Color.web("#444444"));

        instrBlock.getChildren().addAll(instrTitle, instrText);

        // Day mood cells (scrollable)
        ScrollPane moodScroll = new ScrollPane();
        moodScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        moodScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        moodScroll.setFitToHeight(true);
        moodScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

        HBox moodRow = new HBox(0);
        moodRow.setAlignment(Pos.CENTER_LEFT);

        // Day number header
        VBox dayCol = new VBox(0);
        HBox dayNumRow = new HBox(0);
        for (int d = 1; d <= daysInMonth; d++) {
            Label dayNum = new Label(String.valueOf(d));
            dayNum.setPrefWidth(34);
            dayNum.setPrefHeight(20);
            dayNum.setAlignment(Pos.CENTER);
            dayNum.setFont(Font.font("Arial", FontWeight.BOLD, 9));
            dayNum.setStyle("-fx-background-color: #4A5568; -fx-text-fill: white;");
            dayNumRow.getChildren().add(dayNum);
        }

        // Mood emoji row
        HBox emojiRow = new HBox(0);
        for (int d = 1; d <= daysInMonth; d++) {
            final int day = d;
            String currentMood = moods.getOrDefault(d, null);
            String emoji = currentMood != null ?
                MonthlyMoodPanel.MOOD_EMOJIS.getOrDefault(currentMood, "❓") : "·";

            Label cell = new Label(emoji);
            cell.setPrefWidth(34);
            cell.setPrefHeight(36);
            cell.setAlignment(Pos.CENTER);
            cell.setFont(Font.font(18));
            cell.setStyle("-fx-background-color: " + (currentMood != null ? "#FFF9C4" : "#FAFAFA") +
                "; -fx-border-color: #E0E0E0; -fx-border-width: 0 1 1 0; -fx-cursor: hand;");
            cell.setTooltip(new Tooltip("Day " + day + ": " + (currentMood != null ? currentMood : "Not set") +
                "\n\nClick to change mood"));

            cell.setOnMouseClicked(e -> showMoodPicker(day, cell));
            emojiRow.getChildren().add(cell);
        }

        dayCol.getChildren().addAll(dayNumRow, emojiRow);
        moodScroll.setContent(dayCol);
        HBox.setHgrow(moodScroll, Priority.ALWAYS);

        // Mood catalogue (right side)
        VBox catalogue = buildMoodCatalogue();
        catalogue.setPrefWidth(280);
        catalogue.setMinWidth(280);

        mainRow.getChildren().addAll(instrBlock, moodScroll, catalogue);
        getChildren().addAll(sectionTitle, mainRow);
    }

    private VBox buildMoodCatalogue() {
        VBox panel = new VBox(0);
        panel.setStyle("-fx-background-color: #F8F9FA; -fx-border-color: #DEE2E6; -fx-border-width: 0 0 0 2;");
        panel.setPadding(new Insets(8));

        Label title = new Label("Mood Catalogue");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 11));
        title.setTextFill(Color.web("#1a1a1a"));
        title.setStyle("-fx-font-style: italic;");
        title.setPadding(new Insets(0, 0, 6, 0));

        HBox moodRow = new HBox(12);
        moodRow.setAlignment(Pos.CENTER);

        for (String mood : MonthlyMoodPanel.MOOD_ORDER) {
            VBox moodCard = new VBox(2);
            moodCard.setAlignment(Pos.CENTER);
            moodCard.setPadding(new Insets(4, 8, 4, 8));
            moodCard.setStyle("-fx-background-color: white; -fx-background-radius: 6; " +
                "-fx-border-color: #DEE2E6; -fx-border-radius: 6;");

            String emoji = MonthlyMoodPanel.MOOD_EMOJIS.getOrDefault(mood, "❓");
            Label emojiLbl = new Label(emoji);
            emojiLbl.setFont(Font.font(20));

            Label nameLbl = new Label(mood);
            nameLbl.setFont(Font.font("Arial", 9));
            nameLbl.setTextFill(Color.web("#333333"));

            moodCard.getChildren().addAll(emojiLbl, nameLbl);
            moodRow.getChildren().add(moodCard);
        }

        panel.getChildren().addAll(title, moodRow);
        return panel;
    }

    private void showMoodPicker(int day, Label cell) {
        ContextMenu menu = new ContextMenu();

        MenuItem clearItem = new MenuItem("❌  Clear mood");
        clearItem.setOnAction(e -> {
            goalDAO.setMood(year, month, day, null);
            onDataChanged.run();
        });
        menu.getItems().add(clearItem);
        menu.getItems().add(new SeparatorMenuItem());

        for (String mood : MonthlyMoodPanel.MOOD_ORDER) {
            String emoji = MonthlyMoodPanel.MOOD_EMOJIS.get(mood);
            MenuItem item = new MenuItem(emoji + "  " + mood);
            item.setOnAction(e -> {
                goalDAO.setMood(year, month, day, mood);
                onDataChanged.run();
            });
            menu.getItems().add(item);
        }

        menu.show(cell, javafx.geometry.Side.BOTTOM, 0, 0);
    }
}
