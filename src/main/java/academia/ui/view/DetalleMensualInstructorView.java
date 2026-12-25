package academia.ui.view;

import academia.ui.Iconos;
import academia.ui.UIComponents;
import academia.ui.model.Models.DetalleLiquidacion;
import academia.ui.model.Models.Instructor;
import academia.ui.service.DatosDemo;
import academia.ui.service.InstructorService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;

public class DetalleMensualInstructorView extends VBox {

    private final InstructorService instructorService;
    private final Instructor instructor;
    private final Consumer<String> onIrAFinanzas;

    private ComboBox<String> cbMes;
    private TableView<DetalleLiquidacion> table;
    private ObservableList<DetalleLiquidacion> listaLiquidacion;

    private Label lblHoras;
    private Label lblMontoBase;
    private Label lblDescuentoRetrasos;
    private Label lblTotalPagar;

    private TextField txtMontoLiquidar;
    private DatePicker dpFechaPago;
    private RadioButton rbYape;
    private RadioButton rbEfectivo;

    public DetalleMensualInstructorView(Instructor instructor, Consumer<String> onIrAFinanzas) {
        this.instructorService = DatosDemo.getInstancia();
        this.instructor = instructor != null ? instructor : new Instructor(
                "-",
                "-",
                List.of(),
                "-",
                BigDecimal.ZERO,
                "-"
        );
        this.onIrAFinanzas = onIrAFinanzas;

        setSpacing(24);
        setPadding(new Insets(16, 0, 0, 0));

        construirVista();
    }

    private void construirVista() {
        // Cabecera
        academia.ui.ResponsiveToolbar cabecera = new academia.ui.ResponsiveToolbar(12);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        Label lblSub = new Label("Tarifa: " + UIComponents.formatMoney(instructor.tarifaHora()) + "/hora • " + String.join(" y ", instructor.disciplinas()));
        lblSub.getStyleClass().add("page-subtitle");

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        cbMes = new ComboBox<>();
        cbMes.getItems().setAll(UIComponents.periodosMensuales());
        cbMes.setValue(cbMes.getItems().getFirst());
        cbMes.setStyle("-fx-font-size: 12px; -fx-background-color: white; -fx-border-color: #e2e8f0; -fx-border-radius: 8px; -fx-padding: 2px 8px;");

        cabecera.getChildren().addAll(lblSub, sp, cbMes);

        // Tabla de sesiones y puntualidad
        VBox cardTabla = new VBox(0);
        cardTabla.getStyleClass().add("card");
        VBox.setVgrow(cardTabla, Priority.ALWAYS);

        HBox tblHeader = new HBox(8);
        tblHeader.setAlignment(Pos.CENTER_LEFT);
        tblHeader.setPadding(new Insets(14, 20, 14, 20));
        tblHeader.setStyle("-fx-background-color: #f8fafc; -fx-border-color: transparent transparent #e2e8f0 transparent;");

        Label tblTit = new Label("Control de horas y penalidades");
        tblTit.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: #0f172a;");
        Region spT = new Region();
        HBox.setHgrow(spT, Priority.ALWAYS);
        Label tblStats = new Label();
        tblStats.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        tblHeader.getChildren().addAll(tblTit, spT, tblStats);

        table = new TableView<>();
        table.getStyleClass().add("ritmo-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPrefHeight(220);

        TableColumn<DetalleLiquidacion, String> colFec = new TableColumn<>("FECHA");
        colFec.setCellValueFactory(d -> new SimpleStringProperty(UIComponents.formatDate(d.getValue().fecha())));
        colFec.setMinWidth(75);
        colFec.setPrefWidth(90);

        TableColumn<DetalleLiquidacion, String> colProg = new TableColumn<>("HORA PROGRAMADA");
        colProg.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().horaProgramada()));
        colProg.setMinWidth(85);
        colProg.setPrefWidth(105);

        TableColumn<DetalleLiquidacion, String> colEnt = new TableColumn<>("HORA DE ENTRADA");
        colEnt.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().horaEntrada()));
        colEnt.setMinWidth(85);
        colEnt.setPrefWidth(105);

        TableColumn<DetalleLiquidacion, Void> colRet = new TableColumn<>("RETRASO (MINUTOS)");
        colRet.setMinWidth(75);
        colRet.setPrefWidth(95);
        colRet.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() >= listaLiquidacion.size()) {
                    setGraphic(null);
                } else {
                    DetalleLiquidacion d = listaLiquidacion.get(getIndex());
                    Label lbl = new Label(d.retrasoMinutos() + " min");
                    if (d.retrasoMinutos() > 0) {
                        lbl.setStyle("-fx-font-weight: 700; -fx-text-fill: #d97706;");
                    } else {
                        lbl.setStyle("-fx-text-fill: #94a3b8;");
                    }
                    setGraphic(lbl);
                }
            }
        });

        TableColumn<DetalleLiquidacion, Void> colDesc = new TableColumn<>("DESCUENTO 30%");
        colDesc.setMinWidth(95);
        colDesc.setPrefWidth(125);
        colDesc.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() >= listaLiquidacion.size()) {
                    setGraphic(null);
                } else {
                    DetalleLiquidacion d = listaLiquidacion.get(getIndex());
                    if (d.descuentoAplicado()) {
                        Label badge = new Label("Descuento aplicado (-30%)");
                        badge.setStyle("-fx-background-color: #fee2e2; -fx-text-fill: #dc2626; -fx-font-size: 11px; -fx-font-weight: 700; -fx-padding: 3px 8px; -fx-background-radius: 4px;");
                        setGraphic(badge);
                    } else {
                        CheckBox chk = new CheckBox("Aplicar");
                        chk.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
                        chk.setOnAction(e -> {
                            instructorService.aplicarDescuento(d);
                            listaLiquidacion.set(getIndex(), new DetalleLiquidacion(
                                    d.fecha(), d.horaProgramada(), d.horaEntrada(), d.retrasoMinutos(), true,
                                    d.subtotal().multiply(new BigDecimal("0.70"))
                            ));
                            table.refresh();
                            recalcularTotales();
                        });
                        setGraphic(chk);
                    }
                }
            }
        });

        TableColumn<DetalleLiquidacion, String> colSub = new TableColumn<>("SUBTOTAL");
        colSub.setCellValueFactory(d -> new SimpleStringProperty(UIComponents.formatMoney(d.getValue().subtotal())));
        colSub.setMinWidth(75);
        colSub.setPrefWidth(90);
        colSub.setCellFactory(col -> new TableCell<>() {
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

        table.getColumns().addAll(colFec, colProg, colEnt, colRet, colDesc, colSub);

        listaLiquidacion = FXCollections.observableArrayList(instructorService.getLiquidacion(instructor.nombre(), cbMes.getValue()));
        tblStats.textProperty().bind(javafx.beans.binding.Bindings.size(listaLiquidacion).asString("Sesiones: %d"));
        table.setItems(listaLiquidacion);
        cardTabla.getChildren().addAll(tblHeader, table);

        // Sección inferior: 2 columnas (5/12 y 7/12)
        academia.ui.ResponsiveRow bottomRow = new academia.ui.ResponsiveRow(24, 380).primerAncho(380);

        // Tarjeta Resumen Económico
        VBox cardResumen = new VBox(16);
        cardResumen.getStyleClass().add("card");
        cardResumen.setPadding(new Insets(24));
        cardResumen.setMinWidth(0);
        cardResumen.setPrefWidth(380);
        cardResumen.setMaxWidth(Double.MAX_VALUE);

        Label lblResTit = new Label("Liquidación del periodo");
        lblResTit.setStyle("-fx-font-size: 14px; -fx-font-weight: 700; -fx-text-fill: #0f172a; -fx-border-color: transparent transparent #e2e8f0 transparent; -fx-border-width: 0 0 1px 0; -fx-padding: 0 0 8px 0;");
        lblResTit.setMaxWidth(Double.MAX_VALUE);

        VBox filasRes = new VBox(10);
        HBox rHoras = new HBox(new Label("Horas dictadas acumuladas:"), UIComponents.spacer(), lblHoras = new Label("16.0 hrs"));
        rHoras.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");
        lblHoras.setStyle("-fx-font-weight: 700; -fx-text-fill: #0f172a;");

        HBox rBase = new HBox(new Label("Monto base por horas:"), UIComponents.spacer(), lblMontoBase = new Label("S/ 720.00"));
        rBase.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");
        lblMontoBase.setStyle("-fx-font-weight: 700; -fx-text-fill: #0f172a;");

        HBox rDesc = new HBox(new Label("Descuento por retrasos (30% manual):"), UIComponents.spacer(), lblDescuentoRetrasos = new Label("- S/ 20.25"));
        rDesc.setStyle("-fx-background-color: #fef2f2; -fx-padding: 6px 10px; -fx-background-radius: 6px; -fx-font-size: 12px; -fx-text-fill: #dc2626; -fx-font-weight: 700;");
        lblDescuentoRetrasos.setStyle("-fx-font-weight: 700; -fx-text-fill: #dc2626;");

        HBox rTotal = new HBox(new Label("TOTAL A PAGAR:"), UIComponents.spacer(), lblTotalPagar = new Label("S/ 699.75"));
        rTotal.setStyle("-fx-border-color: #cbd5e1 transparent transparent transparent; -fx-padding: 10px 0 0 0; -fx-font-size: 14px; -fx-font-weight: 800; -fx-text-fill: #0f172a;");
        lblTotalPagar.setStyle("-fx-font-size: 18px; -fx-font-weight: 800; -fx-text-fill: #1d4ed8;");

        filasRes.getChildren().addAll(rHoras, rBase, rDesc, rTotal);
        cardResumen.getChildren().addAll(lblResTit, filasRes);

        // Tarjeta Formulario Registrar Pago al Instructor
        VBox cardPago = new VBox(16);
        cardPago.getStyleClass().add("card");
        cardPago.setPadding(new Insets(24));
        HBox.setHgrow(cardPago, Priority.ALWAYS);

        HBox headerPago = new HBox(8);
        headerPago.setAlignment(Pos.CENTER_LEFT);
        headerPago.setStyle("-fx-border-color: transparent transparent #e2e8f0 transparent; -fx-border-width: 0 0 1px 0; -fx-padding: 0 0 8px 0;");
        Label lblFormTit = new Label("Registrar pago al instructor", Iconos.crear("payments", 18, "-color-primary"));
        lblFormTit.setStyle("-fx-font-size: 14px; -fx-font-weight: 700; -fx-text-fill: #0f172a;");
        Region spP = new Region();
        HBox.setHgrow(spP, Priority.ALWAYS);
        Label lblImpacta = new Label("Impacta Finanzas");
        lblImpacta.setStyle("-fx-background-color: #eff6ff; -fx-text-fill: #1d4ed8; -fx-font-size: 10px; -fx-font-weight: 700; -fx-padding: 2px 8px; -fx-background-radius: 9999px;");
        headerPago.getChildren().addAll(lblFormTit, spP, lblImpacta);

        GridPane gridP = new GridPane();
        gridP.setHgap(16);
        gridP.setVgap(12);

        VBox fMonto = new VBox(4);
        Label lMonto = new Label("Monto a liquidar (S/)");
        lMonto.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        txtMontoLiquidar = new TextField("0.00");
        txtMontoLiquidar.setStyle("-fx-font-weight: 700; -fx-font-size: 13px;");
        fMonto.getChildren().addAll(lMonto, txtMontoLiquidar);

        VBox fFecha = new VBox(4);
        Label lFecha = new Label("Fecha de pago");
        lFecha.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        dpFechaPago = new DatePicker(LocalDate.now());
        dpFechaPago.setStyle("-fx-font-size: 12px;");
        fFecha.getChildren().addAll(lFecha, dpFechaPago);

        VBox fMet = new VBox(4);
        Label lMet = new Label("Método de desembolso");
        lMet.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        ToggleGroup tg = new ToggleGroup();
        rbYape = new RadioButton("Yape");
        rbYape.setToggleGroup(tg);
        rbYape.setSelected(true);
        rbYape.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: #7e22ce;");
        rbEfectivo = new RadioButton("Efectivo");
        rbEfectivo.setToggleGroup(tg);
        rbEfectivo.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: #059669;");
        HBox rBox = new HBox(16, rbYape, rbEfectivo);
        fMet.getChildren().addAll(lMet, rBox);

        gridP.add(fMonto, 0, 0);
        gridP.add(fFecha, 1, 0);
        gridP.add(fMet, 0, 1, 2, 1);

        Separator sepFP = new Separator();

        HBox footP = new HBox(12);
        footP.setAlignment(Pos.CENTER_LEFT);
        Label lblAviso = new Label("* Este pago se registrará automáticamente como egreso en el módulo de Finanzas.");
        lblAviso.setStyle("-fx-font-size: 10px; -fx-text-fill: #64748b; -fx-font-style: italic;");
        Region spFoot = new Region();
        HBox.setHgrow(spFoot, Priority.ALWAYS);

        Button btnPagar = new Button("Registrar pago", Iconos.crear("check", 16, "white"));
        btnPagar.getStyleClass().addAll("button", "btn-primary");
        btnPagar.setStyle("-fx-font-size: 12px; -fx-padding: 8px 18px;");
        btnPagar.setOnAction(e -> registrarPago());

        footP.getChildren().addAll(lblAviso, spFoot, btnPagar);

        academia.ui.ResponsiveForms.adaptar(gridP, 620, false);
        cardPago.getChildren().addAll(headerPago, gridP, sepFP, footP);

        bottomRow.getChildren().addAll(cardResumen, cardPago);

        getChildren().addAll(cabecera, cardTabla, bottomRow);
        recalcularTotales();
        cbMes.setOnAction(e -> {
            listaLiquidacion.setAll(instructorService.getLiquidacion(instructor.nombre(), cbMes.getValue()));
            recalcularTotales();
        });
    }

    private void recalcularTotales() {
        BigDecimal sum = BigDecimal.ZERO;
        for (DetalleLiquidacion d : listaLiquidacion) {
            sum = sum.add(d.subtotal());
        }
        lblHoras.setText(listaLiquidacion.size() + " sesiones");
        lblMontoBase.setText(UIComponents.formatMoney(instructor.tarifaHora().multiply(BigDecimal.valueOf(listaLiquidacion.size()))));
        lblDescuentoRetrasos.setText(UIComponents.formatMoney(instructor.tarifaHora().multiply(BigDecimal.valueOf(listaLiquidacion.size())).subtract(sum)));
        lblTotalPagar.setText(UIComponents.formatMoney(sum));
        // Dos decimales: el campo enseñaba «85.0000», que no es un importe en soles.
        txtMontoLiquidar.setText(sum.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString());
    }

    private void registrarPago() {
        BigDecimal monto;
        try {
            monto = new BigDecimal(txtMontoLiquidar.getText().trim());
        } catch (Exception ex) {
            new Alert(Alert.AlertType.WARNING, "Monto inválido.").showAndWait();
            return;
        }

        LocalDate fecha = dpFechaPago.getValue() != null ? dpFechaPago.getValue() : LocalDate.now();
        String metodo = rbYape.isSelected() ? "Yape" : "Efectivo";

        instructorService.registrarPagoInstructor(instructor.nombre(), monto, fecha, metodo);

        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle("Pago registrado");
        a.setHeaderText("Egreso registrado con éxito");
        a.setContentText("Se registró el pago de " + UIComponents.formatMoney(monto) + " a " + instructor.nombre() + ".\nEl egreso ya aparece reflejado en el módulo de Finanzas.");
        a.showAndWait();

        if (onIrAFinanzas != null) {
            onIrAFinanzas.accept("Finanzas");
        }
    }
}
