package academia.ui.view;

import academia.ui.Iconos;
import academia.ui.UIComponents;
import academia.ui.model.Models.Matricula;
import academia.ui.model.Models.Pago;
import academia.ui.service.DatosDemo;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.print.PrinterJob;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public class BoletaView extends VBox {

    // Constantes de la academia según diseño y requerimientos
    // La direccion y el RUC salen de la configuracion guardada, no de una
    // constante: si la academia se muda o cambia de RUC, la nota de venta tiene
    // que salir con lo nuevo sin tocar el codigo.
    private static academia.ui.model.Models.Academia academia() {
        return academia.ui.service.DatosDemo.getInstance().academia();
    }

    private final Pago pago;
    private final Runnable onVolver;

    public BoletaView(Pago pago, Runnable onVolver) {
        this.pago = pago != null ? pago : new Pago(
                "-",
                "-",
                "-",
                "-",
                "-",
                BigDecimal.ZERO,
                "-",
                LocalDate.now()
        );
        this.onVolver = onVolver;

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
        // Cabecera de la vista
        HBox cabecera = new HBox(12);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        Button btnVolver = new Button("", Iconos.crear("arrow_back", 18, "-color-slate-600"));
        btnVolver.getStyleClass().addAll("button", "btn-secondary");
        btnVolver.setOnAction(e -> {
            if (onVolver != null) onVolver.run();
        });

        Label lblTitulo = new Label("Nota de venta");
        lblTitulo.getStyleClass().add("page-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnImprimir = new Button("Imprimir", Iconos.crear("print", 16, "white"));
        btnImprimir.getStyleClass().addAll("button", "btn-primary");
        btnImprimir.setStyle("-fx-font-size: 13px; -fx-padding: 8px 18px;");

        cabecera.getChildren().addAll(btnVolver, lblTitulo, spacer, btnImprimir);

        // Hoja de la boleta (diseño tipo A5 / voucher centrado)
        VBox boletaHoja = new VBox(24);
        boletaHoja.setMaxWidth(680);
        boletaHoja.setStyle(
                "-fx-background-color: white; " +
                "-fx-border-color: #cbd5e1; " +
                "-fx-border-width: 1px; " +
                "-fx-border-radius: 16px; " +
                "-fx-background-radius: 16px; " +
                "-fx-padding: 40px; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.06), 12, 0, 0, 4);"
        );

        // 1. Encabezado de la boleta
        HBox headerBox = new HBox(20);
        headerBox.setAlignment(Pos.TOP_LEFT);

        VBox datosAcademia = new VBox(4);
        academia.ui.model.Models.Academia ficha = academia();
        Label lblDir = new Label(ficha.direccion());
        lblDir.setStyle("-fx-font-size: 11px; -fx-text-fill: #475569;");
        datosAcademia.getChildren().addAll(UIComponents.logoNewDance(144), lblDir);
        if (ficha.ruc() != null && !ficha.ruc().isBlank()) {
            Label lblRuc = new Label("RUC: " + ficha.ruc() + "  ·  Documento sin valor tributario");
            lblRuc.setStyle("-fx-font-size: 11px; -fx-text-fill: #475569;");
            datosAcademia.getChildren().add(lblRuc);
        }

        Region headerSp = new Region();
        HBox.setHgrow(headerSp, Priority.ALWAYS);

        // Cuadro lateral derecho con el número de boleta
        VBox boletaNumBox = new VBox(2);
        boletaNumBox.setAlignment(Pos.CENTER);
        boletaNumBox.setPadding(new Insets(12, 20, 12, 20));
        boletaNumBox.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #0f172a; -fx-border-width: 2px; -fx-border-radius: 12px; -fx-background-radius: 12px; -fx-min-width: 200px;");

        Label lblTipoComp = new Label("NOTA DE VENTA");
        lblTipoComp.setStyle("-fx-font-size: 11px; -fx-font-weight: 800; -fx-text-fill: #0f172a;");
        Label lblElec = new Label("Documento interno");
        lblElec.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #64748b;");
        Label lblNum = new Label(pago.numeroBoleta() != null && !pago.numeroBoleta().equals("--") ? pago.numeroBoleta() : "LOCAL-000001");
        lblNum.setStyle("-fx-font-size: 17px; -fx-font-weight: 800; -fx-text-fill: #1d4ed8; -fx-padding: 4px 0 0 0;");
        boletaNumBox.getChildren().addAll(lblTipoComp, lblElec, lblNum);

        headerBox.getChildren().addAll(datosAcademia, headerSp, boletaNumBox);

        Separator sep1 = new Separator();
        sep1.setStyle("-fx-opacity: 0.6;");

        // 2. Datos del cliente y emisión
        HBox clienteBox = new HBox(20);
        clienteBox.setAlignment(Pos.TOP_LEFT);

        VBox colCliIzq = new VBox(6);
        Label lblSenor = new Label("Señor(a): " + pago.alumnoNombre());
        lblSenor.setStyle("-fx-font-size: 12px; -fx-text-fill: #0f172a; -fx-font-weight: 700;");
        Label lblDni = new Label("Código de alumno: " + pago.codigo());
        lblDni.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");
        colCliIzq.getChildren().addAll(lblSenor, lblDni);

        Region cliSp = new Region();
        HBox.setHgrow(cliSp, Priority.ALWAYS);

        VBox colCliDer = new VBox(6);
        colCliDer.setAlignment(Pos.TOP_RIGHT);
        Label lblFecha = new Label("Fecha de emisión: " + UIComponents.formatDate(pago.fecha()));
        lblFecha.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");
        Label lblMet = new Label("Método de pago: " + pago.metodo());
        lblMet.setStyle("-fx-font-size: 12px; -fx-text-fill: #7e22ce; -fx-font-weight: 700;");
        Label lblMon = new Label("Moneda: Soles (PEN)");
        lblMon.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");
        colCliDer.getChildren().addAll(lblFecha, lblMet, lblMon);

        clienteBox.getChildren().addAll(colCliIzq, cliSp, colCliDer);

        // 3. Tabla de conceptos
        VBox tablaConceptos = new VBox(0);
        tablaConceptos.setStyle("-fx-border-color: #e2e8f0; -fx-border-radius: 10px; -fx-background-radius: 10px; -fx-overflow: hidden;");

        HBox tblHead = new HBox();
        tblHead.setPadding(new Insets(10, 14, 10, 14));
        tblHead.setStyle("-fx-background-color: #f1f5f9; -fx-border-color: transparent transparent #e2e8f0 transparent;");

        Label thDesc = new Label("DESCRIPCIÓN");
        thDesc.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #334155;");
        HBox.setHgrow(thDesc, Priority.ALWAYS);

        Label thCant = new Label("CANT.");
        thCant.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #334155; -fx-pref-width: 60px; -fx-alignment: center;");

        Label thPre = new Label("P. UNITARIO");
        thPre.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #334155; -fx-pref-width: 100px; -fx-alignment: center-right;");

        Label thTot = new Label("TOTAL");
        thTot.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #334155; -fx-pref-width: 100px; -fx-alignment: center-right;");

        tblHead.getChildren().addAll(thDesc, thCant, thPre, thTot);

        HBox tblRow = new HBox();
        tblRow.setPadding(new Insets(12, 14, 12, 14));
        tblRow.setAlignment(Pos.CENTER_LEFT);

        VBox descCol = new VBox(2);
        Label tdNombre = new Label(pago.concepto());
        tdNombre.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: #0f172a;");
        Label tdSub = new Label("Concepto registrado para el alumno");
        tdSub.setStyle("-fx-font-size: 10px; -fx-text-fill: #64748b;");
        descCol.getChildren().addAll(tdNombre, tdSub);
        HBox.setHgrow(descCol, Priority.ALWAYS);

        Label tdCant = new Label("1");
        tdCant.setStyle("-fx-font-size: 12px; -fx-pref-width: 60px; -fx-alignment: center; -fx-text-fill: #334155;");

        String strMonto = UIComponents.formatMoney(pago.monto());
        Label tdPre = new Label(strMonto);
        tdPre.setStyle("-fx-font-size: 12px; -fx-pref-width: 100px; -fx-alignment: center-right; -fx-text-fill: #334155;");

        Label tdTot = new Label(strMonto);
        tdTot.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-pref-width: 100px; -fx-alignment: center-right; -fx-text-fill: #0f172a;");

        tblRow.getChildren().addAll(descCol, tdCant, tdPre, tdTot);
        tablaConceptos.getChildren().addAll(tblHead, tblRow);

        // 4. Totales
        BigDecimal total = pago.monto() != null ? pago.monto() : BigDecimal.ZERO;

        HBox totalesContainer = new HBox();
        totalesContainer.setAlignment(Pos.TOP_RIGHT);

        VBox totalesBox = new VBox(6);
        totalesBox.setPrefWidth(240);

        HBox rTotal = new HBox(new Label("TOTAL PAGADO:"), UIComponents.spacer(), new Label(strMonto));
        rTotal.setStyle("-fx-font-size: 13px; -fx-font-weight: 800; -fx-text-fill: #1d4ed8; -fx-padding: 6px 0 4px 0; -fx-border-color: #cbd5e1 transparent transparent transparent;");

        totalesBox.getChildren().add(rTotal);
        BigDecimal saldo = saldoTrasElPago(pago);
        if (saldo != null) {
            boolean debe = saldo.signum() > 0;
            HBox rSaldo = new HBox(new Label("Saldo restante:"), UIComponents.spacer(),
                    new Label(UIComponents.formatMoney(saldo)));
            rSaldo.setStyle("-fx-background-color: " + (debe ? "#fef3c7" : "#ecfdf5")
                    + "; -fx-text-fill: " + (debe ? "#b45309" : "#16a34a")
                    + "; -fx-font-size: 11px; -fx-font-weight: 700; -fx-padding: 4px 8px; -fx-background-radius: 6px;");
            totalesBox.getChildren().add(rSaldo);
        }
        totalesContainer.getChildren().add(totalesBox);

        // 5. Pie de boleta
        Separator sepPie = new Separator();
        sepPie.setStyle("-fx-opacity: 0.5;");

        VBox pieBox = new VBox(3);
        pieBox.setAlignment(Pos.CENTER);
        Label lblGracias = new Label("¡Gracias por entrenar y bailar con nosotros!");
        lblGracias.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: #334155;");
        Label lblAviso = new Label("Documento interno sin valor tributario. Consérvelo para cualquier gestión administrativa.");
        lblAviso.setStyle("-fx-font-size: 10px; -fx-text-fill: #94a3b8;");
        pieBox.getChildren().addAll(lblGracias, lblAviso);

        boletaHoja.getChildren().addAll(headerBox, sep1, clienteBox, tablaConceptos, totalesContainer, sepPie, pieBox);

        // Acción Imprimir
        btnImprimir.setOnAction(e -> {
            PrinterJob job = PrinterJob.createPrinterJob();
            if (job != null && job.showPrintDialog(getScene().getWindow())) {
                boolean success = job.printPage(boletaHoja);
                if (success) {
                    job.endJob();
                }
            }
        });

        // Contenedor centrado para la hoja
        HBox hojaWrapper = new HBox(boletaHoja);
        hojaWrapper.setAlignment(Pos.CENTER);
        VBox.setVgrow(hojaWrapper, Priority.ALWAYS);

        getChildren().addAll(cabecera, hojaWrapper);
    }

    /**
     * Lo que el alumno sigue debiendo despues de este pago, o null cuando el
     * pago no cuelga de ninguna matricula.
     *
     * Estaba escrito «S/ 0.00» a pelo: la nota de venta de un pago parcial
     * afirmaba que no quedaba nada por pagar, en verde y en el documento que
     * se le entrega al alumno.
     */
    static BigDecimal saldoTrasElPago(Pago pago) {
        if (pago == null || pago.codigo() == null || pago.codigo().isBlank()) return null;
        Matricula m = DatosDemo.getInstance().matriculaActual(pago.codigo());
        return m == null ? null : m.saldoPendiente();
    }

}
