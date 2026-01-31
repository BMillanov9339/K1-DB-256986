package com.ru.mag.db.jdbc.gui;

import com.ru.mag.db.jdbc.util.DBUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.*;
import javafx.event.ActionEvent;
import javafx.scene.Node;
import javafx.stage.Stage;

public class TableController {
    @FXML private TableView<ObservableList<String>> tableView1;
    @FXML private Label testLabel;
    private String currentTableName;

    public void setTableResultset(ResultSet resultSet, String labelText) throws SQLException {
        this.currentTableName = labelText;

        testLabel.setText(labelText.toUpperCase() + " List");


        tableView1.getColumns().clear();
        tableView1.getItems().clear();
        ObservableList<ObservableList<String>> data = FXCollections.observableArrayList();

        ResultSetMetaData metaData = resultSet.getMetaData();
        int columnCount = metaData.getColumnCount();


        for (int i = 0; i < columnCount; i++) {
            final int colIndex = i;
            TableColumn<ObservableList<String>, String> col = new TableColumn<>(metaData.getColumnName(i + 1));


            col.setCellValueFactory(param -> {
                ObservableList<String> row = param.getValue();
                return new SimpleStringProperty((row != null && colIndex < row.size()) ? row.get(colIndex) : "");
            });

            tableView1.getColumns().add(col);
        }


        while (resultSet.next()) {
            ObservableList<String> row = FXCollections.observableArrayList();
            for (int i = 1; i <= columnCount; i++) {
                String value = resultSet.getString(i);
                row.add(value != null ? value : "NULL");
            }
            data.add(row);
            System.out.println("Прочитане от DB: " + row);
        }


        tableView1.setItems(data);

        if (data.isEmpty()) {
            System.out.println("ГРЕШКА: Няма данни в ResultSet за таблица " + labelText);
        }
    }

    @FXML
    private void onDeleteRow() {

        ObservableList<String> selectedRow = tableView1.getSelectionModel().getSelectedItem();

        if (selectedRow == null) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setContentText("Моля, изберете ред за изтриване!");
            alert.showAndWait();
            return;
        }


        String idColumnName = tableView1.getColumns().get(0).getText();
        String idValue = selectedRow.get(0);

        String sql = "DELETE FROM " + currentTableName + " WHERE " + idColumnName + " = ?";

        try (Connection conn = DBUtil.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, idValue);
            pstmt.executeUpdate();


            tableView1.getItems().remove(selectedRow);
            System.out.println("Изтрито успешно!");

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    @FXML
    private void onBack(ActionEvent event) {

        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();

        stage.close();
    }
    @FXML
    private void onUpdateRow() {

        ObservableList<String> selectedRow = tableView1.getSelectionModel().getSelectedItem();
        if (selectedRow == null) {
            System.out.println("Моля, изберете ред за промяна!");
            return;
        }


        String idValue = selectedRow.get(0);
        String columnName = tableView1.getColumns().get(1).getText();


        TextInputDialog dialog = new TextInputDialog(selectedRow.get(1));
        dialog.setTitle("Обновяване");
        dialog.setHeaderText("Промяна на стойност за ID: " + idValue);
        dialog.setContentText("Въведете ново име:");

        Optional<String> result = dialog.showAndWait();
        if (result.isPresent()) {
            String newValue = result.get();


            String sql = "UPDATE " + currentTableName + " SET " + columnName + " = ? WHERE " +
                    tableView1.getColumns().get(0).getText() + " = ?";

            try (Connection conn = DBUtil.getInstance().getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {

                pstmt.setString(1, newValue);
                pstmt.setString(2, idValue);

                pstmt.executeUpdate();
                System.out.println("Успешно обновяване!");


                onRefresh();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private void onRefresh() {
    }

    @FXML
    private void onAddRow() {

        ObservableList<TableColumn<ObservableList<String>, ?>> columns = tableView1.getColumns();
        List<String> newValues = new ArrayList<>();


        for (TableColumn<ObservableList<String>, ?> col : columns) {
            TextInputDialog dialog = new TextInputDialog();
            dialog.setTitle("Добавяне в " + currentTableName);
            dialog.setHeaderText("Колона: " + col.getText());
            dialog.setContentText("Въведете стойност:");

            Optional<String> result = dialog.showAndWait();
            if (result.isPresent()) {
                newValues.add(result.get());
            } else {
                return;
            }
        }
        if (newValues.isEmpty()) {
            System.out.println("Грешка: Няма въведени данни!");
            return;
        }


        StringBuilder sql = new StringBuilder("INSERT INTO " + currentTableName + " VALUES (");
        for (int i = 0; i < newValues.size(); i++) {
            sql.append(i == 0 ? "?" : ", ?");
        }
        sql.append(")");


        try (Connection conn = DBUtil.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < newValues.size(); i++) {
                pstmt.setString(i + 1, newValues.get(i));
            }

            pstmt.executeUpdate();

            ResultSet rs = DBUtil.getInstance().getAllFromTable(currentTableName);
            setTableResultset(rs, currentTableName);

        } catch (SQLException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Грешка при запис");
            alert.setContentText("Невалидни данни: " + e.getMessage());
            alert.showAndWait();
        }

    }

}