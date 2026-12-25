package academia.ui.view;

import academia.ui.Iconos;
import academia.ui.UIComponents;
import academia.ui.model.Models.Matricula;
import academia.ui.service.DatosDemo;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.beans.InvalidationListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.math.BigDecimal;

public final class DashboardView extends VBox {
    private final DatosDemo datos = DatosDemo.getInstance();
    private final ComboBox<String> periodCombo = new ComboBox<>();
    private final TableView<Matricula> table = new TableView<>();

    public DashboardView() {
        setSpacing(20);
        setPadding(new Insets(24));
        setMinWidth(0);

        // Ajuste dinámico de padding según ancho del dashboard
        widthProperty().addListener((obs, anterior, actual) -> {
            double w = actual.doubleValue();
            if (w < 700) {
                setPadding(new Insets(14));
                setSpacing(14);
            } else if (w < 950) {
                setPadding(new Insets(20));
                setSpacing(18);
            } else {
                setPadding(new Insets(28));
                setSpacing(24);
            }
        });

        // Encabezado
        var title = new Label("Dashboard");
        title.getStyleClass().add("page-title");

        periodCombo.getItems().setAll(UIComponents.periodosMensuales());
        periodCombo.setValue(periodCombo.getItems().getFirst());
        periodCombo.getStyleClass().add("combo-box");

        var periodBox = new HBox(8, Iconos.of("date_range", 18), periodCombo);
        periodBox.setAlignment(Pos.CENTER_LEFT);

        var header = new academia.ui.ResponsiveToolbar(12, title, UIComponents.spacer(), periodBox);
        header.setAlignment(Pos.CENTER_LEFT);

        // 4 Tarjetas de resumen — datos en tiempo real desde DatosDemo
        long alumnosActivos = datos.getAlumnos().stream().filter(a -> "Activo".equalsIgnoreCase(a.estado())).count();
        long matriculasActivas = datos.getMatriculas().stream().filter(m -> "Activa".equalsIgnoreCase(m.estado())).count();
        BigDecimal totalIngresos = datos.getTotalIngresos(periodCombo.getValue());
        BigDecimal totalEgresos = datos.getTotalEgresos(periodCombo.getValue());

        var cardAlumnos = UIComponents.summaryCard("groups", "blue", "Alumnos activos", String.valueOf(alumnosActivos));
        var cardMatriculas = UIComponents.summaryCard("assignment", "green", "Matrículas activas", String.valueOf(matriculasActivas));
        var cardIngresos = UIComponents.summaryCard("payments", "amber", "Ingresos del mes", UIComponents.formatMoney(totalIngresos));
        var cardEgresos = UIComponents.summaryCard("monitoring", "purple", "Egresos del mes", UIComponents.formatMoney(totalEgresos));

        academia.ui.ResponsiveRow cardsRow = new academia.ui.ResponsiveRow(16, 180, cardAlumnos, cardMatriculas, cardIngresos, cardEgresos);
        InvalidationListener actualizarIngresos = observable ->
            ((Label) cardIngresos.lookup(".summary-value")).setText(UIComponents.formatMoney(datos.getTotalIngresos(periodCombo.getValue())));
        periodCombo.setOnAction(e -> {
            actualizarIngresos.invalidated(periodCombo.valueProperty());
            ((Label) cardEgresos.lookup(".summary-value")).setText(UIComponents.formatMoney(datos.getTotalEgresos(periodCombo.getValue())));
        });
        InvalidationListener actualizarAlumnos = observable ->
                ((Label) cardAlumnos.lookup(".summary-value")).setText(Long.toString(datos.getActivos()));
        InvalidationListener actualizarMatriculas = observable -> {
            ((Label) cardMatriculas.lookup(".summary-value")).setText(Long.toString(
                    datos.getMatriculas().stream().filter(m -> "Activa".equalsIgnoreCase(m.estado())).count()));
            table.getItems().setAll(datos.getMatriculas().stream().limit(5).toList());
        };
        sceneProperty().addListener((o, anterior, actual) -> {
            if (anterior != null) {
                datos.getAlumnos().removeListener(actualizarAlumnos);
                datos.getMatriculas().removeListener(actualizarMatriculas);
                datos.getPagos().removeListener(actualizarIngresos);
            }
            if (actual != null) {
                datos.getAlumnos().addListener(actualizarAlumnos);
                datos.getMatriculas().addListener(actualizarMatriculas);
                datos.getPagos().addListener(actualizarIngresos);
                actualizarAlumnos.invalidated(datos.getAlumnos());
                actualizarMatriculas.invalidated(datos.getMatriculas());
                actualizarIngresos.invalidated(datos.getPagos());
            }
        });

        // Tabla "Últimos matriculados"
        var tableTitle = new Label("Últimos matriculados");
        tableTitle.getStyleClass().add("card-title");
        var updatedLbl = new Label("Actualizado hoy");
        updatedLbl.getStyleClass().add("muted-text");
        var tableHeader = new HBox(tableTitle, UIComponents.spacer(), updatedLbl);
        tableHeader.setAlignment(Pos.CENTER_LEFT);
        tableHeader.setPadding(new Insets(18, 20, 14, 20));

        configureTable();

        var tableCard = new VBox(tableHeader, table);
        tableCard.getStyleClass().add("table-panel");
        VBox.setVgrow(table, Priority.ALWAYS);

        getChildren().addAll(header, cardsRow, tableCard);
    }

    private void configureTable() {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setMinHeight(280);

        var colCod = new TableColumn<Matricula, String>("CÓDIGO");
        colCod.setMinWidth(65);
        colCod.setPrefWidth(75);
        colCod.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().codigo()));

        var colAlum = new TableColumn<Matricula, String>("ALUMNO");
        colAlum.setMinWidth(120);
        colAlum.setPrefWidth(170);
        colAlum.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().alumnoNombre()));

        var colPlan = new TableColumn<Matricula, String>("PLAN");
        colPlan.setMinWidth(100);
        colPlan.setPrefWidth(130);
        colPlan.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().planDetalle()));

        var colFecha = new TableColumn<Matricula, String>("FECHA");
        colFecha.setMinWidth(75);
        colFecha.setPrefWidth(90);
        colFecha.setCellValueFactory(c -> new ReadOnlyStringWrapper(UIComponents.formatDate(c.getValue().fechaInicio())));

        var colEstado = new TableColumn<Matricula, String>("ESTADO");
        colEstado.setMinWidth(80);
        colEstado.setPrefWidth(95);
        colEstado.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().estado()));
        colEstado.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setGraphic(empty || item == null ? null : UIComponents.statusBadge(item));
            }
        });

        table.getColumns().addAll(colCod, colAlum, colPlan, colFecha, colEstado);
        table.setItems(FXCollections.observableArrayList(datos.getMatriculas().stream().limit(5).toList()));
    }
}
