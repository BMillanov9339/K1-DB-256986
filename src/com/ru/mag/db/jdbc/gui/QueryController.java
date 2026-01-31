package com.ru.mag.db.jdbc.gui;

import com.ru.mag.db.jdbc.util.DBUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.beans.property.SimpleStringProperty;
import javafx.stage.Stage;
import javafx.scene.Node;
import javafx.event.ActionEvent;
import java.sql.*;

public class QueryController {
    @FXML private ComboBox<String> querySelector;
    @FXML private TextField parameterField;
    @FXML private TableView<ObservableList<String>> resultsTable;

    @FXML
    public void initialize() {

        querySelector.setItems(FXCollections.observableArrayList(
                "1. Списък на всички туристи",
                "2. Търсене на турист по ID",
                "3. Служители със заплата над X",
                "4. Всички дестинации (Адреси)",
                "5. Хотели с повече от X работници",
                "6. Транспортни фирми в град X",
                "7. Услуги на дата (YYYY-MM-DD)",
                "8. Име на гид за маршрут X",
                "9. Шофьори в компания с ID X",
                "10. Всички природни паркове",
                "11. СЛОЖНА: Агенти със заплата над 2000, извършили по-малко от 5 резервации в период от време",
                "12. СЛОЖНА: Туристи, отишли на повече от 2 екскурзии към дестинация",
                "13. СЛОЖНА: Компании за транспорт, поели повече екскурзии от шофьорите си"
        ));
    }

    @FXML
    private void handleExecuteQuery() {
        String selected = querySelector.getValue();
        if (selected == null) return;


        String p = parameterField.getText().trim();
        String sql = "";

        if (selected.startsWith("11.")) {

            sql = "SELECT a.employee_id, e.name, COUNT(r.reservation_id) AS stays " +
                    "FROM Agent a " +
                    "JOIN Employee e ON a.employee_id = e.employee_id " +
                    "LEFT JOIN Service s ON s.employee_id = a.employee_id " +
                    "LEFT JOIN Reservation r ON r.service_id = s.service_id " +
                    "    AND s.service_date BETWEEN DATE '2025-01-01' AND DATE '2025-12-31' " +
                    "WHERE e.salary > 2000 " +
                    "GROUP BY a.employee_id, e.name " +
                    "HAVING COUNT(r.reservation_id) < 5";
        } else if (selected.startsWith("12.")) {

            sql = "SELECT t.tourist_id, t.name, COUNT(e.excursion_id) AS excursions " +
                    "FROM Tourist t " +
                    "JOIN Service s ON t.tourist_id = s.tourist_id " +
                    "JOIN Reservation r ON s.service_id = r.service_id " +
                    "JOIN Excursion e ON e.destination_id = 1 " +
                    "WHERE s.service_date BETWEEN DATE '2025-01-01' AND DATE '2025-12-31' " +
                    "GROUP BY t.tourist_id, t.name " +
                    "HAVING COUNT(e.excursion_id) > 2";
        } else if (selected.startsWith("13.")) {

            sql = "SELECT tc.company_id, tc.name " +
                    "FROM TransportCompany tc " +
                    "LEFT JOIN Excursion e ON tc.company_id = e.company_id " +
                    "LEFT JOIN Driver d ON tc.company_id = d.company_id " +
                    "GROUP BY tc.company_id, tc.name " +
                    "HAVING COUNT(DISTINCT e.excursion_id) > COUNT(DISTINCT d.driver_id)";
        }

        else if (selected.startsWith("1.")) sql = "SELECT * FROM Tourist";
        else if (selected.startsWith("2.")) sql = "SELECT * FROM Tourist WHERE tourist_id = " + p;
        else if (selected.startsWith("3.")) sql = "SELECT name, salary FROM Employee WHERE salary > " + p;
        else if (selected.startsWith("4.")) sql = "SELECT name, address FROM Destination";
        else if (selected.startsWith("5.")) sql = "SELECT * FROM Hotel WHERE workers_count > " + p;
        else if (selected.startsWith("6.")) sql = "SELECT * FROM TransportCompany WHERE address = '" + p + "'";
        else if (selected.startsWith("7.")) sql = "SELECT * FROM Service WHERE service_date = TO_DATE('" + p + "', 'YYYY-MM-DD')";
        else if (selected.startsWith("8.")) sql = "SELECT e.name FROM Guide g JOIN Employee e ON g.employee_id = e.employee_id WHERE g.route = '" + p + "'";
        else if (selected.startsWith("9.")) sql = "SELECT * FROM Driver WHERE company_id = " + p;
        else if (selected.startsWith("10.")) sql = "SELECT * FROM NaturalPark";

        if (!sql.isEmpty()) {
            executeAndFillTable(sql);
        }
    }

    private void executeAndFillTable(String sql) {

        resultsTable.getColumns().clear();
        resultsTable.getItems().clear();

        ObservableList<ObservableList<String>> data = FXCollections.observableArrayList();

        try (Connection conn = DBUtil.getInstance().getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            ResultSetMetaData metaData = rs.getMetaData();
            int columnCount = metaData.getColumnCount();

            for (int i = 0; i < columnCount; i++) {
                final int j = i;
                TableColumn<ObservableList<String>, String> col = new TableColumn<>(metaData.getColumnName(i + 1));
                col.setCellValueFactory(param -> new SimpleStringProperty(param.getValue().get(j)));
                resultsTable.getColumns().add(col);
            }

            while (rs.next()) {
                ObservableList<String> row = FXCollections.observableArrayList();
                for (int i = 1; i <= columnCount; i++) {
                    row.add(rs.getString(i) != null ? rs.getString(i) : "");
                }
                data.add(row);
            }
            resultsTable.setItems(data);

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void onBack(ActionEvent event) {
        ((Stage) ((Node) event.getSource()).getScene().getWindow()).close();
    }
}