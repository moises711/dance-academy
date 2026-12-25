package academia.ui.view;

import academia.ui.Iconos;
import academia.ui.UIComponents;
import academia.ui.model.Models.Pago;
import academia.ui.service.DatosDemo;
import academia.ui.service.PagoService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.function.Consumer;

public class PagosListView extends VBox {

    private final PagoService pagoService;
    private final Runnable onRegistrarPago;
    private final Consumer<Pago> onVerBoleta;

    private TextField txtBuscar;
    private ComboBox<String> cbEstado;
    private TableView<Pago> table;
    private FilteredList<Pago> filteredList;

    public PagosListView(Runnable onRegistrarPago, Consumer<Pago> onVerBoleta) {
        this.pagoService = DatosDemo.getInstancia();
        this.onRegistrarPago = onRegistrarPago;
        this.onVerBoleta = onVerBoleta;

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
        // Cabecera superior con título, buscador, filtro de estado y botón
        academia.ui.ResponsiveToolbar cabecera = new academia.ui.ResponsiveToolbar(16);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        Label lblTitulo = new Label("Pagos");
        lblTitulo.getStyleClass().add("page-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Buscador
        HBox searchBox = new HBox(8);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.setStyle("-fx-background-color: white; -fx-border-color: #e2e8f0; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 0 10px;");
        searchBox.getChildren().addAll(
                Iconos.crear("search", 16, "-color-slate-400"),
                txtBuscar = new TextField()
        );
        txtBuscar.setPromptText("Buscar por nota de venta o alumno...");
        txtBuscar.setPrefWidth(220);
        txtBuscar.setStyle("-fx-background-color: transparent; -fx-border-color: transparent; -fx-padding: 8px 0; -fx-font-size: 12px;");

        // Filtro por estado
        cbEstado = new ComboBox<>();
        cbEstado.getItems().addAll("Todos los estados", "Pagado", "Pendiente", "Vencido", "Anulado");
        cbEstado.setValue("Todos los estados");
        cbEstado.setStyle("-fx-font-size: 12px; -fx-background-color: white; -fx-border-color: #e2e8f0; -fx-border-radius: 8px; -fx-padding: 2px 6px;");

        // Botón "Registrar pago"
        Button btnRegistrar = new Button("Registrar pago", Iconos.crear("add", 16, "white"));
        btnRegistrar.getStyleClass().addAll("button", "btn-primary");
        btnRegistrar.setStyle("-fx-font-size: 12px; -fx-padding: 8px 16px;");
        btnRegistrar.setOnAction(e -> {
            if (onRegistrarPago != null) onRegistrarPago.run();
        });

        cabecera.getChildren().addAll(lblTitulo, spacer, searchBox, cbEstado, btnRegistrar);

        // Contenedor tarjeta de la tabla
        VBox cardTabla = new VBox(0);
        cardTabla.getStyleClass().add("card");
        VBox.setVgrow(cardTabla, Priority.ALWAYS);

        table = new TableView<>();
        table.getStyleClass().add("ritmo-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(table, Priority.ALWAYS);

        // 1. Código
        TableColumn<Pago, String> colCodigo = new TableColumn<>("CÓDIGO");
        colCodigo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().codigo()));
        colCodigo.setMinWidth(60);
        colCodigo.setPrefWidth(70);

        // 2. Alumno
        TableColumn<Pago, String> colAlumno = new TableColumn<>("ALUMNO");
        colAlumno.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().alumnoNombre()));
        colAlumno.setMinWidth(110);
        colAlumno.setPrefWidth(150);

        // 3. Concepto
        TableColumn<Pago, String> colConcepto = new TableColumn<>("CONCEPTO");
        colConcepto.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().concepto()));
        colConcepto.setMinWidth(110);
        colConcepto.setPrefWidth(160);

        // 4. Método
        TableColumn<Pago, String> colMetodo = new TableColumn<>("MÉTODO");
        colMetodo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().metodo()));
        colMetodo.setMinWidth(70);
        colMetodo.setPrefWidth(85);
        colMetodo.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    Label chip = new Label(item);
                    if ("Yape".equalsIgnoreCase(item)) {
                        chip.setStyle("-fx-background-color: #f3e8ff; -fx-text-fill: #7e22ce; -fx-font-size: 11px; -fx-font-weight: 700; -fx-padding: 3px 8px; -fx-background-radius: 4px;");
                    } else {
                        chip.setStyle("-fx-background-color: #ecfdf5; -fx-text-fill: #059669; -fx-font-size: 11px; -fx-font-weight: 700; -fx-padding: 3px 8px; -fx-background-radius: 4px;");
                    }
                    setGraphic(chip);
                }
            }
        });

        // 5. N.º de boleta
        TableColumn<Pago, String> colBoleta = new TableColumn<>("N.º DE NOTA DE VENTA");
        colBoleta.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().numeroBoleta()));
        colBoleta.setMinWidth(80);
        colBoleta.setPrefWidth(100);

        // 6. Monto (S/)
        TableColumn<Pago, String> colMonto = new TableColumn<>("MONTO (S/)");
        colMonto.setCellValueFactory(d -> new SimpleStringProperty(UIComponents.formatMoney(d.getValue().monto())));
        colMonto.setMinWidth(75);
        colMonto.setPrefWidth(90);
        colMonto.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    Pago p = getTableRow() != null ? getTableRow().getItem() : null;
                    if (p != null && "Vencido".equalsIgnoreCase(p.estado())) {
                        setStyle("-fx-text-fill: #dc2626; -fx-font-weight: 700;");
                    } else {
                        setStyle("-fx-text-fill: #0f172a; -fx-font-weight: 700;");
                    }
                }
            }
        });

        // 7. Estado
        TableColumn<Pago, String> colEstado = new TableColumn<>("ESTADO");
        colEstado.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().estado()));
        colEstado.setMinWidth(75);
        colEstado.setPrefWidth(85);
        colEstado.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    setGraphic(UIComponents.crearBadgeEstado(item));
                }
            }
        });

        // 8. Fecha
        TableColumn<Pago, String> colFecha = new TableColumn<>("FECHA");
        colFecha.setCellValueFactory(d -> new SimpleStringProperty(UIComponents.formatDate(d.getValue().fecha())));
        colFecha.setMinWidth(75);
        colFecha.setPrefWidth(85);

        // 9. Acciones
        TableColumn<Pago, Void> colAcciones = new TableColumn<>("ACCIONES");
        colAcciones.setMinWidth(80);
        colAcciones.setPrefWidth(95);
        colAcciones.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() >= filteredList.size()) {
                    setGraphic(null);
                } else {
                    Pago p = filteredList.get(getIndex());
                    if (p.numeroBoleta() == null || p.numeroBoleta().equals("--") || p.numeroBoleta().isEmpty()) {
                        Label lblSin = new Label("Sin nota de venta");
                        lblSin.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");
                        setGraphic(lblSin);
                    } else {
                        Button btnVer = new Button("Ver nota de venta", Iconos.crear("receipt", 14, "#2563eb"));
                        btnVer.setStyle("-fx-background-color: transparent; -fx-text-fill: #2563eb; -fx-font-size: 11px; -fx-font-weight: 700; -fx-padding: 2px 6px; -fx-cursor: hand;");
                        btnVer.setOnAction(e -> {
                            if (onVerBoleta != null) onVerBoleta.accept(p);
                        });
                        setGraphic(btnVer);
                    }
                    setAlignment(Pos.CENTER_RIGHT);
                }
            }
        });

        table.getColumns().addAll(colCodigo, colAlumno, colConcepto, colMetodo, colBoleta, colMonto, colEstado, colFecha, colAcciones);

        ObservableList<Pago> masterList = pagoService.getPagos();
        filteredList = new FilteredList<>(masterList, p -> true);
        table.setItems(filteredList);

        // Listeners filtros
        txtBuscar.textProperty().addListener((obs, ov, nv) -> aplicarFiltros());
        cbEstado.valueProperty().addListener((obs, ov, nv) -> aplicarFiltros());

        cardTabla.getChildren().add(table);
        getChildren().addAll(cabecera, cardTabla);
    }

    private void aplicarFiltros() {
        String q = txtBuscar.getText() == null ? "" : txtBuscar.getText().toLowerCase().trim();
        String est = cbEstado.getValue();

        filteredList.setPredicate(p -> {
            boolean matchQ = q.isEmpty() ||
                    p.alumnoNombre().toLowerCase().contains(q) ||
                    p.codigo().toLowerCase().contains(q) ||
                    (p.numeroBoleta() != null && p.numeroBoleta().toLowerCase().contains(q));

            boolean matchEst = "Todos los estados".equals(est) ||
                    (est != null && est.equalsIgnoreCase(p.estado()));

            return matchQ && matchEst;
        });
    }
}
