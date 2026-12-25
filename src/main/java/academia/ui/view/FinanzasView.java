package academia.ui.view;

import academia.ui.Iconos;
import academia.ui.UIComponents;
import academia.ui.model.Models.Egreso;
import academia.ui.service.DatosDemo;
import academia.ui.service.FinanzasService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.util.Map;

public class FinanzasView extends VBox {

    private final FinanzasService finanzasService;

    private ComboBox<String> cbPeriodo;
    private Label lblValIngresos;
    private Label lblValEgresos;
    private Label lblValBalance;

    private BarChart<String, Number> barChart;
    private PieChart pieChart;
    private TableView<Egreso> tblEgresos;
    private ObservableList<Egreso> listaEgresos;

    public FinanzasView() {
        this.finanzasService = DatosDemo.getInstancia();

        setSpacing(20);
        setPadding(new Insets(24));
        setMinWidth(0);
        getStyleClass().add("content-area");

        widthProperty().addListener((obs, anterior, actual) -> {
            double w = actual.doubleValue();
            if (w < 700) {
                setPadding(new Insets(14));
                setSpacing(14);
            } else if (w < 950) {
                setPadding(new Insets(20));
                setSpacing(18);
            } else {
                setPadding(new Insets(32));
                setSpacing(24);
            }
        });

        construirVista();
    }

    private void construirVista() {
        // Cabecera con selector de periodo
        academia.ui.ResponsiveToolbar cabecera = new academia.ui.ResponsiveToolbar(16);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        VBox titBox = new VBox(2);
        Label lblTit = new Label("Finanzas");
        lblTit.getStyleClass().add("page-title");
        Label lblSub = new Label("Control de ingresos por matrículas y egresos a instructores");
        lblSub.getStyleClass().add("page-subtitle");
        titBox.getChildren().addAll(lblTit, lblSub);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox perBox = new HBox(6);
        perBox.setAlignment(Pos.CENTER_LEFT);
        perBox.setStyle("-fx-background-color: white; -fx-border-color: #e2e8f0; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 4px 10px;");
        cbPeriodo = new ComboBox<>();
        cbPeriodo.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-background-color: transparent; -fx-border-color: transparent;");
        perBox.getChildren().addAll(Iconos.crear("date_range", 16, "-color-slate-400"), cbPeriodo);

        var mesesConActividad = finanzasService.getIngresosVsEgresosMensuales();
        var formatoPeriodo = java.time.format.DateTimeFormatter.ofPattern(
                "MMMM yyyy", java.util.Locale.forLanguageTag("es-PE"));
        var periodosFinancieros = mesesConActividad.keySet().stream()
                .map(java.time.YearMonth::parse)
                .sorted(java.util.Comparator.reverseOrder())
                .map(mes -> mes.atDay(1).format(formatoPeriodo))
                .toList();
        cbPeriodo.getItems().setAll(periodosFinancieros);
        cbPeriodo.setValue(periodosFinancieros.getFirst());

        cabecera.getChildren().addAll(titBox, spacer, perBox);

        // Tres tarjetas resumen (Ingresos, Egresos, Balance)
        academia.ui.ResponsiveRow kpiRow = new academia.ui.ResponsiveRow(20, 250);
        kpiRow.setAlignment(Pos.CENTER);

        VBox cardIng = crearKpiCard("trending_up", "#16a34a", "#dcfce7", "TOTAL DE INGRESOS", UIComponents.formatMoney(finanzasService.getTotalIngresos(cbPeriodo.getValue())), "Cobros confirmados", "#16a34a", "#f0fdf4");
        VBox cardEgr = crearKpiCard("trending_down", "#dc2626", "#fee2e2", "TOTAL DE EGRESOS (INSTRUCTORES)", UIComponents.formatMoney(finanzasService.getTotalEgresos(cbPeriodo.getValue())), "Egresos registrados", "#64748b", "#f8fafc");
        VBox cardBal = crearKpiCard("account_balance", "#1d4ed8", "#e0f2fe", "BALANCE NETO", UIComponents.formatMoney(finanzasService.getBalanceNeto(cbPeriodo.getValue())), "Ingresos menos egresos", "#1d4ed8", "#eff6ff");

        lblValIngresos = (Label) ((VBox) ((HBox) cardIng.getChildren().get(0)).getChildren().get(1)).getChildren().get(1);
        lblValEgresos = (Label) ((VBox) ((HBox) cardEgr.getChildren().get(0)).getChildren().get(1)).getChildren().get(1);
        lblValBalance = (Label) ((VBox) ((HBox) cardBal.getChildren().get(0)).getChildren().get(1)).getChildren().get(1);
        HBox.setHgrow(cardIng, Priority.ALWAYS);
        HBox.setHgrow(cardEgr, Priority.ALWAYS);
        HBox.setHgrow(cardBal, Priority.ALWAYS);
        kpiRow.getChildren().addAll(cardIng, cardEgr, cardBal);

        // Fila Gráficos (8/12 y 4/12)
        academia.ui.ResponsiveRow chartsRow = new academia.ui.ResponsiveRow(24, 400).ultimoAncho(380);
        chartsRow.setAlignment(Pos.TOP_LEFT);

        // 1. Gráfico de barras: Ingresos vs Egresos mensuales
        VBox cardBar = new VBox(12);
        cardBar.getStyleClass().add("card");
        cardBar.setPadding(new Insets(20));
        HBox.setHgrow(cardBar, Priority.ALWAYS);

        HBox headBar = new HBox(8);
        headBar.setAlignment(Pos.CENTER_LEFT);
        headBar.setStyle("-fx-border-color: transparent transparent #f1f5f9 transparent; -fx-border-width: 0 0 1px 0; -fx-padding: 0 0 8px 0;");
        Label lblBarTit = new Label("Ingresos vs. Egresos mensuales (S/)");
        lblBarTit.setStyle("-fx-font-size: 14px; -fx-font-weight: 700; -fx-text-fill: #0f172a;");
        Region spB = new Region();
        HBox.setHgrow(spB, Priority.ALWAYS);
        Label legIng = new Label("• Ingresos");
        legIng.setStyle("-fx-text-fill: #2563eb; -fx-font-weight: 700; -fx-font-size: 11px;");
        Label legEgr = new Label("• Egresos (Instructores)");
        legEgr.setStyle("-fx-text-fill: #f87171; -fx-font-weight: 700; -fx-font-size: 11px;");
        headBar.getChildren().addAll(lblBarTit, spB, legIng, legEgr);

        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        barChart = new BarChart<>(xAxis, yAxis);
        barChart.setLegendVisible(false);
        barChart.setAnimated(false);
        barChart.setPrefHeight(260);

        XYChart.Series<String, Number> seriesIng = new XYChart.Series<>();
        seriesIng.setName("Ingresos");
        XYChart.Series<String, Number> seriesEgr = new XYChart.Series<>();
        seriesEgr.setName("Egresos");

        barChart.getData().addAll(seriesIng, seriesEgr);
        Runnable actualizarGrafico = () -> {
            var meses = finanzasService.getIngresosVsEgresosMensuales();
            seriesIng.getData().setAll(meses.entrySet().stream()
                    .map(e -> new XYChart.Data<String, Number>(e.getKey(), e.getValue()[0])).toList());
            seriesEgr.getData().setAll(meses.entrySet().stream()
                    .map(e -> new XYChart.Data<String, Number>(e.getKey(), e.getValue()[1])).toList());
        };
        actualizarGrafico.run();

        cardBar.getChildren().addAll(headBar, barChart);

        // 2. Gráfico circular: Egresos por instructor
        VBox cardPie = new VBox(12);
        cardPie.getStyleClass().add("card");
        cardPie.setPadding(new Insets(20));
        cardPie.setMinWidth(0);
        cardPie.setPrefWidth(380);
        cardPie.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(cardPie, Priority.ALWAYS);

        Label lblPieTit = new Label("Egresos por instructor");
        lblPieTit.setStyle("-fx-font-size: 14px; -fx-font-weight: 700; -fx-text-fill: #0f172a; -fx-border-color: transparent transparent #f1f5f9 transparent; -fx-border-width: 0 0 1px 0; -fx-padding: 0 0 8px 0;");
        lblPieTit.setMaxWidth(Double.MAX_VALUE);

        ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();
        Map<String, BigDecimal> egresosInst = finanzasService.getEgresosPorInstructor(cbPeriodo.getValue());
        for (Map.Entry<String, BigDecimal> e : egresosInst.entrySet()) {
            pieData.add(new PieChart.Data(e.getKey(), e.getValue().doubleValue()));
        }

        pieChart = new PieChart(pieData);
        pieChart.setLegendVisible(true);
        pieChart.setAnimated(false);
        pieChart.setPrefHeight(260);

        cardPie.getChildren().addAll(lblPieTit, pieChart);

        chartsRow.getChildren().addAll(cardBar, cardPie);

        // Historial de egresos (Solo lectura)
        VBox cardHist = new VBox(0);
        cardHist.getStyleClass().add("card");

        HBox headHist = new HBox(8);
        headHist.setAlignment(Pos.CENTER_LEFT);
        headHist.setPadding(new Insets(16, 20, 16, 20));
        headHist.setStyle("-fx-background-color: #f8fafc; -fx-border-color: transparent transparent #e2e8f0 transparent;");

        VBox titHistBox = new VBox(2);
        Label lblHistTit = new Label("Historial de egresos (Solo lectura)");
        lblHistTit.setStyle("-fx-font-size: 14px; -fx-font-weight: 700; -fx-text-fill: #0f172a;");
        Label lblHistSub = new Label("Los egresos se generan automáticamente al registrar pagos en el módulo de Instructores.");
        lblHistSub.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
        titHistBox.getChildren().addAll(lblHistTit, lblHistSub);

        Region spH = new Region();
        HBox.setHgrow(spH, Priority.ALWAYS);

        HBox badgeLock = new HBox(4, Iconos.crear("lock", 13, "#64748b"), new Label("Sincronización automática"));
        badgeLock.setAlignment(Pos.CENTER);
        badgeLock.setStyle("-fx-background-color: #f1f5f9; -fx-padding: 4px 10px; -fx-background-radius: 9999px;");
        ((Label) badgeLock.getChildren().get(1)).setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #475569;");

        headHist.getChildren().addAll(titHistBox, spH, badgeLock);

        tblEgresos = new TableView<>();
        tblEgresos.getStyleClass().add("ritmo-table");
        tblEgresos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tblEgresos.setPrefHeight(220);

        TableColumn<Egreso, String> colFec = new TableColumn<>("FECHA");
        colFec.setCellValueFactory(d -> new SimpleStringProperty(UIComponents.formatDate(d.getValue().fecha())));
        colFec.setMinWidth(75);
        colFec.setPrefWidth(90);

        TableColumn<Egreso, String> colInst = new TableColumn<>("INSTRUCTOR");
        colInst.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().instructor()));
        colInst.setMinWidth(120);
        colInst.setPrefWidth(180);

        TableColumn<Egreso, String> colMon = new TableColumn<>("MONTO (S/)");
        colMon.setCellValueFactory(d -> new SimpleStringProperty(UIComponents.formatMoney(d.getValue().monto())));
        colMon.setMinWidth(80);
        colMon.setPrefWidth(100);
        colMon.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    setStyle("-fx-font-weight: 800; -fx-text-fill: #dc2626;");
                }
            }
        });

        TableColumn<Egreso, String> colMet = new TableColumn<>("MÉTODO");
        colMet.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().metodo()));
        colMet.setMinWidth(75);
        colMet.setPrefWidth(90);
        colMet.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    if ("Yape".equalsIgnoreCase(item)) {
                        setStyle("-fx-font-weight: 800; -fx-text-fill: #7e22ce; -fx-alignment: center-right;");
                    } else {
                        setStyle("-fx-font-weight: 800; -fx-text-fill: #059669; -fx-alignment: center-right;");
                    }
                }
            }
        });

        tblEgresos.getColumns().addAll(colFec, colInst, colMon, colMet);

        listaEgresos = finanzasService.getHistorialEgresos();
        tblEgresos.setItems(listaEgresos);

        cardHist.getChildren().addAll(headHist, tblEgresos);

        getChildren().setAll(cabecera, kpiRow, chartsRow, cardHist);
        Runnable actualizarResumen = () -> {
            lblValIngresos.setText(UIComponents.formatMoney(finanzasService.getTotalIngresos(cbPeriodo.getValue())));
            lblValEgresos.setText(UIComponents.formatMoney(finanzasService.getTotalEgresos(cbPeriodo.getValue())));
            lblValBalance.setText(UIComponents.formatMoney(finanzasService.getBalanceNeto(cbPeriodo.getValue())));
            pieChart.getData().setAll(finanzasService.getEgresosPorInstructor(cbPeriodo.getValue()).entrySet().stream().map(d -> new PieChart.Data(d.getKey(), d.getValue().doubleValue())).toList());
        };
        cbPeriodo.setOnAction(e -> actualizarResumen.run());
        sceneProperty().addListener((o, anterior, actual) -> {
            if (actual != null) {
                actualizarResumen.run();
                actualizarGrafico.run();
            }
        });
    }

    private VBox crearKpiCard(String iconName, String iconColor, String iconBg, String titulo, String valor, String badgeText, String badgeColor, String badgeBg) {
        VBox card = new VBox(10);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(20));

        HBox top = new HBox(14);
        top.setAlignment(Pos.CENTER_LEFT);

        StackPane iconBox = new StackPane(Iconos.crear(iconName, 22, iconColor));
        iconBox.setStyle(String.format("-fx-background-color: %s; -fx-background-radius: 12px; -fx-pref-width: 44px; -fx-pref-height: 44px;", iconBg));

        VBox txts = new VBox(2);
        Label lblT = new Label(titulo);
        lblT.setStyle("-fx-font-size: 10px; -fx-font-weight: 800; -fx-text-fill: #64748b; -fx-text-transform: uppercase;");
        Label lblV = new Label(valor);
        lblV.setStyle("-fx-font-size: 22px; -fx-font-weight: 800; -fx-text-fill: #0f172a;");
        Label badge = new Label(badgeText);
        badge.setStyle(String.format("-fx-font-size: 10px; -fx-font-weight: 700; -fx-text-fill: %s; -fx-background-color: %s; -fx-padding: 2px 6px; -fx-background-radius: 4px;", badgeColor, badgeBg));
        txts.getChildren().addAll(lblT, lblV, badge);

        top.getChildren().addAll(iconBox, txts);
        card.getChildren().add(top);
        return card;
    }
}
