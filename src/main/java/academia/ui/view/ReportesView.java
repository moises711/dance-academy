package academia.ui.view;

import academia.ui.Iconos;
import academia.ui.UIComponents;
import academia.ui.model.Models.FilaReporte;
import academia.ui.service.DatosDemo;
import academia.ui.service.ReporteService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

public class ReportesView extends VBox {

    private final ReporteService reporteService;

    private ComboBox<String> cbTipo;
    private DatePicker dpDesde;
    private DatePicker dpHasta;
    private Label lblSubtituloTabla;
    private Label lblRegistrosCount;
    private TableView<FilaReporte> table;
    private ObservableList<FilaReporte> listaFilas;
    private Label lblTotalPeriodo;

    public ReportesView() {
        this.reporteService = DatosDemo.getInstancia();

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
        // Cabecera
        VBox titBox = new VBox(2);
        Label lblTit = new Label("Reportes");
        lblTit.getStyleClass().add("page-title");
        Label lblSub = new Label("Exportación de datos analíticos y auditoría");
        lblSub.getStyleClass().add("page-subtitle");
        titBox.getChildren().addAll(lblTit, lblSub);

        // Barra de Configuración y Filtros
        academia.ui.ResponsiveToolbar configCard = new academia.ui.ResponsiveToolbar(16);
        configCard.getStyleClass().add("card");
        configCard.setPadding(new Insets(16, 20, 16, 20));
        configCard.setAlignment(Pos.CENTER_LEFT);

        VBox boxTipo = new VBox(4);
        Label lTip = new Label("Tipo de reporte");
        lTip.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        cbTipo = new ComboBox<>();
        cbTipo.getItems().addAll(
                "Ingresos totales por mes",
                "Pagos pendientes por alumno",
                "Asistencia",
                "Alumnos"
        );
        cbTipo.setValue("Ingresos totales por mes");
        cbTipo.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 8px;");
        cbTipo.setOnAction(e -> actualizarReporte());
        boxTipo.getChildren().addAll(lTip, cbTipo);

        VBox boxDesde = new VBox(4);
        Label lDes = new Label("Desde");
        lDes.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        dpDesde = new DatePicker(LocalDate.now().withDayOfMonth(1));
        dpDesde.setStyle("-fx-font-size: 12px; -fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 8px;");
        dpDesde.setOnAction(e -> actualizarReporte());
        boxDesde.getChildren().addAll(lDes, dpDesde);

        VBox boxHasta = new VBox(4);
        Label lHas = new Label("Hasta");
        lHas.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        dpHasta = new DatePicker(LocalDate.now());
        dpHasta.setStyle("-fx-font-size: 12px; -fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 8px;");
        dpHasta.setOnAction(e -> actualizarReporte());
        boxHasta.getChildren().addAll(lHas, dpHasta);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnExportar = new Button("Exportar CSV", Iconos.crear("download", 16, "white"));
        btnExportar.getStyleClass().addAll("button", "btn-primary");
        btnExportar.setStyle("-fx-font-size: 13px; -fx-padding: 8px 18px;");
        btnExportar.setOnAction(e -> exportarCsv());

        configCard.getChildren().addAll(boxTipo, boxDesde, boxHasta, spacer, btnExportar);

        // Tarjeta con vista previa de tabla
        VBox cardTabla = new VBox(0);
        cardTabla.getStyleClass().add("card");
        VBox.setVgrow(cardTabla, Priority.ALWAYS);

        HBox tblHeader = new HBox(8);
        tblHeader.setAlignment(Pos.CENTER_LEFT);
        tblHeader.setPadding(new Insets(14, 20, 14, 20));
        tblHeader.setStyle("-fx-background-color: #f8fafc; -fx-border-color: transparent transparent #e2e8f0 transparent;");

        lblSubtituloTabla = new Label("Vista previa: Ingresos totales por mes (Noviembre 2026)", Iconos.crear("table_view", 18, "-color-primary"));
        lblSubtituloTabla.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: #0f172a;");
        Region spT = new Region();
        HBox.setHgrow(spT, Priority.ALWAYS);
        lblRegistrosCount = new Label("8 registros encontrados");
        lblRegistrosCount.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        tblHeader.getChildren().addAll(lblSubtituloTabla, spT, lblRegistrosCount);

        table = new TableView<>();
        table.getStyleClass().add("ritmo-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<FilaReporte, String> colFec = new TableColumn<>("FECHA");
        colFec.setCellValueFactory(d -> new SimpleStringProperty(UIComponents.formatDate(d.getValue().fecha())));
        colFec.setMinWidth(75);
        colFec.setPrefWidth(90);

        TableColumn<FilaReporte, String> colBol = new TableColumn<>("N.º NOTA DE VENTA");
        colBol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().numeroBoleta()));
        colBol.setMinWidth(80);
        colBol.setPrefWidth(95);

        TableColumn<FilaReporte, String> colAlu = new TableColumn<>("ALUMNO");
        colAlu.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().alumno()));
        colAlu.setMinWidth(110);
        colAlu.setPrefWidth(150);

        TableColumn<FilaReporte, String> colDis = new TableColumn<>("DISCIPLINA");
        colDis.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().disciplina()));
        colDis.setMinWidth(100);
        colDis.setPrefWidth(130);
        colDis.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    setGraphic(UIComponents.crearChipDisciplina(item));
                }
            }
        });

        TableColumn<FilaReporte, String> colMet = new TableColumn<>("MÉTODO");
        colMet.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().metodo()));
        colMet.setMinWidth(75);
        colMet.setPrefWidth(85);
        colMet.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    if ("Yape".equalsIgnoreCase(item)) {
                        setStyle("-fx-font-weight: 700; -fx-text-fill: #7e22ce;");
                    } else {
                        setStyle("-fx-font-weight: 700; -fx-text-fill: #059669;");
                    }
                }
            }
        });

        TableColumn<FilaReporte, String> colMon = new TableColumn<>("MONTO (S/)");
        colMon.setCellValueFactory(d -> new SimpleStringProperty(UIComponents.formatMoney(d.getValue().monto())));
        colMon.setMinWidth(75);
        colMon.setPrefWidth(90);
        colMon.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    setStyle("-fx-font-weight: 700; -fx-text-fill: #0f172a; -fx-alignment: center-right;");
                }
            }
        });

        table.getColumns().addAll(colFec, colBol, colAlu, colDis, colMet, colMon);

        // Footer paginación y total periodo
        academia.ui.ResponsiveToolbar tblFooter = new academia.ui.ResponsiveToolbar(16);
        tblFooter.setAlignment(Pos.CENTER_LEFT);
        tblFooter.setPadding(new Insets(12, 20, 12, 20));
        tblFooter.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0 transparent transparent transparent;");

        Label lFilas = new Label("Filas por página:");
        lFilas.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
        ComboBox<Integer> cbFilas = new ComboBox<>();
        cbFilas.getItems().addAll(10, 25, 50);
        cbFilas.setValue(10);
        cbFilas.setStyle("-fx-font-size: 11px; -fx-background-color: white; -fx-border-color: #e2e8f0; -fx-border-radius: 6px;");

        Region spF = new Region();
        HBox.setHgrow(spF, Priority.ALWAYS);

        lblTotalPeriodo = new Label("Total periodo: S/ 805.00");
        lblTotalPeriodo.setStyle("-fx-font-size: 13px; -fx-font-weight: 800; -fx-text-fill: #0f172a;");

        Button btnPrev = new Button("", Iconos.crear("chevron_left", 14, "-color-slate-400"));
        btnPrev.setStyle("-fx-background-color: transparent; -fx-padding: 4px;");
        btnPrev.setDisable(true);
        Button btnNext = new Button("", Iconos.crear("chevron_right", 14, "-color-slate-600"));
        btnNext.setStyle("-fx-background-color: transparent; -fx-padding: 4px;");

        tblFooter.getChildren().addAll(lFilas, cbFilas, spF, lblTotalPeriodo, btnPrev, btnNext);

        cardTabla.getChildren().addAll(tblHeader, table, tblFooter);

        actualizarReporte();

        getChildren().addAll(titBox, configCard, cardTabla);
    }

    private void actualizarReporte() {
        String tipo = cbTipo.getValue();
        LocalDate desde = dpDesde.getValue();
        LocalDate hasta = dpHasta.getValue();
        if (desde == null || hasta == null || hasta.isBefore(desde)) return;
        boolean ingresos = tipo.startsWith("Ingresos");
        table.getColumns().get(1).setText(ingresos ? "N.º de nota de venta" : "Código");
        table.getColumns().get(4).setText(ingresos ? "Método" : "Estado");
        table.getColumns().get(5).setVisible(ingresos || tipo.startsWith("Pagos"));

        lblSubtituloTabla.setText("Vista previa: " + tipo);
        listaFilas = reporteService.generarReporte(tipo, desde, hasta);
        table.setItems(listaFilas);
        lblRegistrosCount.setText(listaFilas.size() + " registros encontrados");

        BigDecimal total = reporteService.getTotalPeriodo(tipo, desde, hasta);
        lblTotalPeriodo.setText("Total periodo: " + UIComponents.formatMoney(total));
    }

    /** Contenido del CSV. Separado de la ventana para poder comprobarlo: la
     *  exportacion abre un dialogo del sistema y eso no se prueba solo.
     *  La cabecera sigue al tipo de reporte; antes era fija y decia «nota de
     *  venta» aunque la columna llevara el codigo del alumno. */
    static String csv(String tipo, java.util.List<FilaReporte> filas) {
        boolean ingresos = tipo != null && tipo.startsWith("Ingresos");
        boolean conMonto = ingresos || (tipo != null && tipo.startsWith("Pagos"));
        StringBuilder sb = new StringBuilder();
        sb.append("Fecha,").append(ingresos ? "N\u00ba de nota de venta" : "C\u00f3digo")
          .append(",Alumno,Disciplina,").append(ingresos ? "M\u00e9todo" : "Estado");
        if (conMonto) sb.append(",Monto");
        sb.append('\n');
        for (FilaReporte f : filas) {
            sb.append(campo(UIComponents.formatDate(f.fecha()))).append(',')
              .append(campo(f.numeroBoleta())).append(',')
              .append(campo(f.alumno())).append(',')
              .append(campo(f.disciplina())).append(',')
              .append(campo(f.metodo()));
            if (conMonto) sb.append(',').append(campo(f.monto() == null ? "" : f.monto().toPlainString()));
            sb.append('\n');
        }
        return sb.toString();
    }

    /** Un valor entre comillas, con las comillas de dentro dobladas: sin esto,
     *  un nombre con comillas parte el archivo en dos columnas. */
    private static String campo(String valor) {
        String limpio = valor == null ? "" : valor.replace("\"", "\"\"");
        return '"' + limpio + '"';
    }

    private void exportarCsv() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Guardar reporte como CSV");
        chooser.setInitialFileName("reporte_" + cbTipo.getValue().toLowerCase().replace(" ", "_") + ".csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Archivo CSV (*.csv)", "*.csv"));

        File file = chooser.showSaveDialog(getScene().getWindow());
        if (file == null) return;

        try (OutputStreamWriter writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            // BOM UTF-8 para apertura directa en Excel sin caracteres extraños
            writer.write('\uFEFF');
            writer.write(csv(cbTipo.getValue(), listaFilas));
            writer.flush();

            Alert alert = new Alert(Alert.AlertType.INFORMATION, "Reporte exportado correctamente a:\n" + file.getAbsolutePath());
            alert.showAndWait();
        } catch (Exception ex) {
            new Alert(Alert.AlertType.ERROR, "Error al guardar el archivo: " + ex.getMessage()).showAndWait();
        }
    }
}
