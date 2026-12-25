package academia.ui.view;

import academia.ui.Iconos;
import academia.ui.UIComponents;
import academia.ui.model.Models.*;
import academia.ui.service.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Consumer;

public class RegistrarPagoView extends VBox {

    private final PagoService pagoService;
    private final AlumnoService alumnoService;
    private final MatriculaService matriculaService;
    private final Runnable onVolver;
    private final Consumer<Pago> onPagoGenerado;

    // Listas observables para filtro dinámico
    private final ObservableList<Alumno> listaMatriculados = FXCollections.observableArrayList();
    private final ObservableList<Alumno> listaFiltradaAlumnos = FXCollections.observableArrayList();
    private final ObservableList<Matricula> matriculasDelAlumno = FXCollections.observableArrayList();

    private TextField txtBuscarAlumno;
    private Label lblContadorMatriculados;
    private ComboBox<Alumno> cbAlumno;
    private ComboBox<Matricula> cbMatricula;
    private TextField txtConcepto;
    private TextField txtSaldo;
    private TextField txtMonto;
    private RadioButton rbYape;
    private RadioButton rbEfectivo;
    private TextField txtNumBoleta;

    private BigDecimal saldoActual = BigDecimal.ZERO;

    public RegistrarPagoView(Runnable onVolver, Consumer<Pago> onPagoGenerado) {
        this.pagoService = DatosDemo.getInstancia();
        this.alumnoService = DatosDemo.getInstancia();
        this.matriculaService = DatosDemo.getInstancia();
        this.onVolver = onVolver;
        this.onPagoGenerado = onPagoGenerado;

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

        cargarAlumnosMatriculados();
        construirVista();
    }

    private void cargarAlumnosMatriculados() {
        listaMatriculados.clear();
        Set<String> codigosVistos = new HashSet<>();
        Set<String> dnisVistos = new HashSet<>();

        for (Matricula m : matriculaService.getMatriculas()) {
            String cod = m.codigo() != null ? m.codigo().trim() : "";
            String dni = m.alumnoDni() != null ? m.alumnoDni().trim() : "";

            if (!cod.isEmpty() && codigosVistos.contains(cod)) {
                continue;
            }
            if (!dni.isEmpty() && dnisVistos.contains(dni)) {
                continue;
            }

            Alumno a = null;
            if (!cod.isEmpty()) {
                a = alumnoService.buscarPorCodigo(cod);
            }
            if (a == null && !dni.isEmpty()) {
                a = alumnoService.buscarPorDni(dni);
            }
            if (a == null) {
                String nom = m.alumnoNombre() != null ? m.alumnoNombre() : "Alumno";
                a = new Alumno(
                        cod.isEmpty() ? "----" : cod,
                        dni,
                        nom,
                        "",
                        "",
                        "",
                        LocalDate.of(2000, 1, 1),
                        "Activo"
                );
            }

            listaMatriculados.add(a);
            if (!cod.isEmpty()) codigosVistos.add(cod);
            if (!dni.isEmpty()) dnisVistos.add(dni);
        }

        listaFiltradaAlumnos.setAll(listaMatriculados);
    }

    private void filtrarAlumnos(String query) {
        String q = query != null ? query.trim().toLowerCase() : "";
        if (q.isEmpty()) {
            listaFiltradaAlumnos.setAll(listaMatriculados);
        } else {
            List<Alumno> filtrados = listaMatriculados.stream().filter(a -> {
                boolean matchNom = a.nombreCompleto() != null && a.nombreCompleto().toLowerCase().contains(q);
                boolean matchDni = a.dni() != null && a.dni().toLowerCase().contains(q);
                boolean matchCod = a.codigo() != null && a.codigo().toLowerCase().contains(q);
                return matchNom || matchDni || matchCod;
            }).toList();
            listaFiltradaAlumnos.setAll(filtrados);

            // Si hay exactamente 1 coincidencia, preseleccionarlo
            if (filtrados.size() == 1) {
                cbAlumno.setValue(filtrados.get(0));
            }
        }

        if (lblContadorMatriculados != null) {
            lblContadorMatriculados.setText(listaFiltradaAlumnos.size() + " alumno" + (listaFiltradaAlumnos.size() == 1 ? "" : "s"));
        }
    }

    private void seleccionarAlumno(Alumno al) {
        if (al == null) {
            matriculasDelAlumno.clear();
            cbMatricula.setValue(null);
            txtConcepto.setText("");
            saldoActual = BigDecimal.ZERO;
            txtSaldo.setText("S/ 0.00");
            txtMonto.setText("0.00");
            return;
        }

        String cod = al.codigo() != null ? al.codigo().trim() : "";
        String dni = al.dni() != null ? al.dni().trim() : "";

        List<Matricula> mats = matriculaService.getMatriculas().stream().filter(m ->
            (!cod.isEmpty() && cod.equalsIgnoreCase(m.codigo())) ||
            (!dni.isEmpty() && dni.equalsIgnoreCase(m.alumnoDni()))
        ).toList();

        matriculasDelAlumno.setAll(mats);
        if (!mats.isEmpty()) {
            cbMatricula.setValue(mats.get(0));
            actualizarDatosMatricula(mats.get(0));
        } else {
            cbMatricula.setValue(null);
            txtConcepto.setText("Sin matrícula vigente registrada");
            saldoActual = BigDecimal.ZERO;
            txtSaldo.setText("S/ 0.00");
            txtMonto.setText("0.00");
        }
    }

    private void actualizarDatosMatricula(Matricula m) {
        if (m == null) {
            txtConcepto.setText("");
            saldoActual = BigDecimal.ZERO;
            txtSaldo.setText("S/ 0.00");
            txtMonto.setText("0.00");
            return;
        }
        String planStr = m.plan() != null ? m.plan() : "Plan";
        String discs = (m.disciplinas() != null && !m.disciplinas().isEmpty()) ? " - " + String.join(", ", m.disciplinas()) : "";
        txtConcepto.setText("Matrícula " + planStr + discs);
        saldoActual = m.saldoPendiente() != null ? m.saldoPendiente() : BigDecimal.ZERO;
        txtSaldo.setText(UIComponents.formatMoney(saldoActual));
        txtMonto.setText(saldoActual.compareTo(BigDecimal.ZERO) > 0 ? saldoActual.toPlainString() : "0.00");
    }

    private void construirVista() {
        // Cabecera
        HBox cabecera = new HBox(12);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        Button btnVolver = new Button("", Iconos.crear("arrow_back", 18, "-color-slate-600"));
        btnVolver.getStyleClass().addAll("button", "btn-secondary");
        btnVolver.setOnAction(e -> {
            if (onVolver != null) onVolver.run();
        });

        Label lblTitulo = new Label("Registrar pago");
        lblTitulo.getStyleClass().add("page-title");

        cabecera.getChildren().addAll(btnVolver, lblTitulo);

        // Tarjeta con el formulario
        VBox cardForm = new VBox(28);
        cardForm.getStyleClass().add("card");
        cardForm.setPadding(new Insets(32));
        cardForm.setMaxWidth(860);

        // SECCIÓN 1: ALUMNO Y MATRÍCULA
        VBox sec1 = new VBox(16);
        Label lblSec1 = new Label("DATOS DEL ALUMNO Y MATRÍCULA");
        lblSec1.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #1e40af; -fx-border-color: transparent transparent #e2e8f0 transparent; -fx-border-width: 0 0 1px 0; -fx-padding: 0 0 8px 0;");
        lblSec1.setMaxWidth(Double.MAX_VALUE);

        GridPane grid1 = new GridPane();
        grid1.setHgap(20);
        grid1.setVgap(16);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(50);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(50);
        grid1.getColumnConstraints().addAll(c1, c2);

        // Campo Alumno con Buscador por DNI, Nombre o Código
        VBox fAlumno = new VBox(6);
        lblContadorMatriculados = new Label(listaMatriculados.size() + " matriculados");
        lblContadorMatriculados.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #2563eb;");

        HBox lAlBox = new HBox(new Label("Alumno matriculado *"), UIComponents.spacer(), lblContadorMatriculados);
        ((Label) lAlBox.getChildren().get(0)).setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #334155;");

        // Barra de búsqueda rápida
        HBox searchBox = new HBox(8);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.setStyle("-fx-background-color: white; -fx-border-color: #cbd5e1; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 3px 10px;");

        txtBuscarAlumno = new TextField();
        txtBuscarAlumno.setPromptText("Buscar por DNI, nombre o código...");
        txtBuscarAlumno.setStyle("-fx-background-color: transparent; -fx-border-color: transparent; -fx-padding: 4px 0; -fx-font-size: 12px;");
        HBox.setHgrow(txtBuscarAlumno, Priority.ALWAYS);

        Button btnLimpiar = new Button("", Iconos.of("close", 13, "#94a3b8"));
        btnLimpiar.setStyle("-fx-background-color: transparent; -fx-cursor: hand; -fx-padding: 2px;");
        btnLimpiar.setVisible(false);
        btnLimpiar.setOnAction(e -> {
            txtBuscarAlumno.clear();
            txtBuscarAlumno.requestFocus();
        });

        txtBuscarAlumno.textProperty().addListener((obs, ov, nv) -> {
            btnLimpiar.setVisible(nv != null && !nv.isEmpty());
            filtrarAlumnos(nv);
        });

        searchBox.getChildren().addAll(Iconos.of("search", 15, "#64748b"), txtBuscarAlumno, btnLimpiar);

        cbAlumno = new ComboBox<>();
        cbAlumno.setMaxWidth(Double.MAX_VALUE);
        cbAlumno.setStyle("-fx-background-color: white; -fx-border-color: #cbd5e1; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 4px 8px; -fx-font-size: 12px;");
        cbAlumno.setItems(listaFiltradaAlumnos);
        cbAlumno.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Alumno a, boolean empty) {
                super.updateItem(a, empty);
                if (empty || a == null) {
                    setText(null);
                } else {
                    setText(a.nombreCompleto() + "  (DNI: " + a.dni() + " · Cód: " + a.codigo() + ")");
                    setStyle("-fx-font-size: 12px; -fx-padding: 6px 10px;");
                }
            }
        });
        cbAlumno.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Alumno a, boolean empty) {
                super.updateItem(a, empty);
                if (empty || a == null) {
                    setText("Seleccione alumno matriculado...");
                } else {
                    setText(a.nombreCompleto() + "  (DNI: " + a.dni() + " · Cód: " + a.codigo() + ")");
                    setStyle("-fx-font-weight: 700; -fx-text-fill: #0f172a;");
                }
            }
        });

        cbAlumno.getSelectionModel().selectedItemProperty().addListener((obs, ov, nv) -> {
            seleccionarAlumno(nv);
        });

        fAlumno.getChildren().addAll(lAlBox, searchBox, cbAlumno);

        // Campo Matrícula vigente
        VBox fMatricula = new VBox(6);
        Label lMat = new Label("Matrícula vigente *");
        lMat.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #334155;");

        cbMatricula = new ComboBox<>();
        cbMatricula.setMaxWidth(Double.MAX_VALUE);
        cbMatricula.setStyle("-fx-background-color: white; -fx-border-color: #cbd5e1; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 4px 8px; -fx-font-size: 12px;");
        cbMatricula.setItems(matriculasDelAlumno);
        cbMatricula.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Matricula m, boolean empty) {
                super.updateItem(m, empty);
                if (empty || m == null) {
                    setText(null);
                } else {
                    String saldoStr = m.saldoPendiente() != null ? " · Saldo: " + UIComponents.formatMoney(m.saldoPendiente()) : "";
                    setText("Matrícula #" + m.codigo() + " — " + m.plan() + saldoStr);
                    setStyle("-fx-font-size: 12px; -fx-padding: 6px 10px;");
                }
            }
        });
        cbMatricula.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Matricula m, boolean empty) {
                super.updateItem(m, empty);
                if (empty || m == null) {
                    setText("Seleccione matrícula...");
                } else {
                    String saldoStr = m.saldoPendiente() != null ? " · Saldo: " + UIComponents.formatMoney(m.saldoPendiente()) : "";
                    setText("Matrícula #" + m.codigo() + " — " + m.plan() + saldoStr);
                    setStyle("-fx-font-weight: 700; -fx-text-fill: #0f172a;");
                }
            }
        });

        cbMatricula.getSelectionModel().selectedItemProperty().addListener((obs, ov, nv) -> {
            if (nv != null) {
                actualizarDatosMatricula(nv);
            }
        });

        fMatricula.getChildren().addAll(lMat, cbMatricula);

        // Campo Concepto (autocompletado)
        VBox fConcepto = new VBox(6);
        HBox lConBox = new HBox(new Label("Concepto"), UIComponents.spacer(), new Label("Autocompletado"));
        ((Label) lConBox.getChildren().get(0)).setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        ((Label) lConBox.getChildren().get(2)).setStyle("-fx-font-size: 10px; -fx-font-weight: 600; -fx-text-fill: #2563eb;");
        txtConcepto = new TextField();
        txtConcepto.setEditable(false);
        txtConcepto.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #334155; -fx-font-size: 12px; -fx-border-color: #e2e8f0; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 6px 10px;");
        fConcepto.getChildren().addAll(lConBox, txtConcepto);

        // Campo Saldo pendiente (autocompletado)
        VBox fSaldo = new VBox(6);
        HBox lSalBox = new HBox(new Label("Saldo pendiente"), UIComponents.spacer(), new Label("Autocompletado"));
        ((Label) lSalBox.getChildren().get(0)).setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        ((Label) lSalBox.getChildren().get(2)).setStyle("-fx-font-size: 10px; -fx-font-weight: 600; -fx-text-fill: #d97706;");
        txtSaldo = new TextField("S/ 0.00");
        txtSaldo.setEditable(false);
        txtSaldo.setStyle("-fx-background-color: #fffbeb; -fx-text-fill: #b45309; -fx-border-color: #fde68a; -fx-font-size: 13px; -fx-font-weight: 700; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 6px 10px;");
        fSaldo.getChildren().addAll(lSalBox, txtSaldo);

        grid1.add(fAlumno, 0, 0);
        grid1.add(fMatricula, 1, 0);
        grid1.add(fConcepto, 0, 1);
        grid1.add(fSaldo, 1, 1);
        academia.ui.ResponsiveForms.adaptar(grid1, 620, false);
        sec1.getChildren().addAll(lblSec1, grid1);

        // SECCIÓN 2: DETALLES DEL PAGO Y COMPROBANTE
        VBox sec2 = new VBox(16);
        Label lblSec2 = new Label("DETALLE DEL PAGO Y COMPROBANTE");
        lblSec2.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #1e40af; -fx-border-color: transparent transparent #e2e8f0 transparent; -fx-border-width: 0 0 1px 0; -fx-padding: 0 0 8px 0;");
        lblSec2.setMaxWidth(Double.MAX_VALUE);

        GridPane grid2 = new GridPane();
        grid2.setHgap(20);
        grid2.setVgap(16);
        grid2.getColumnConstraints().addAll(c1, c2);

        // Monto a pagar
        VBox fMonto = new VBox(4);
        Label lMonto = new Label("Monto a pagar (S/)");
        lMonto.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        txtMonto = new TextField("0.00");
        txtMonto.setStyle("-fx-font-size: 14px; -fx-font-weight: 700; -fx-text-fill: #0f172a;");
        fMonto.getChildren().addAll(lMonto, txtMonto);

        // Método de pago
        VBox fMetodo = new VBox(4);
        Label lMetodo = new Label("Método de pago");
        lMetodo.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        ToggleGroup tgMetodo = new ToggleGroup();
        rbYape = new RadioButton("Yape");
        rbYape.setToggleGroup(tgMetodo);
        rbYape.setSelected(true);
        rbYape.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: #7e22ce;");

        rbEfectivo = new RadioButton("Efectivo");
        rbEfectivo.setToggleGroup(tgMetodo);
        rbEfectivo.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: #059669;");

        HBox radioBox = new HBox(16, rbYape, rbEfectivo);
        radioBox.setPadding(new Insets(6, 0, 0, 0));
        fMetodo.getChildren().addAll(lMetodo, radioBox);

        // N.º de boleta autogenerado
        VBox fBoleta = new VBox(4);
        HBox lBolBox = new HBox(new Label("N.º de nota de venta"), UIComponents.spacer(), new Label("Autogenerado"));
        ((Label) lBolBox.getChildren().get(0)).setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        ((Label) lBolBox.getChildren().get(2)).setStyle("-fx-font-size: 10px; -fx-font-weight: 600; -fx-text-fill: #16a34a;");
        txtNumBoleta = new TextField(pagoService.generarSiguienteBoleta());
        txtNumBoleta.setEditable(false);
        txtNumBoleta.setStyle("-fx-background-color: #f1f5f9; -fx-font-size: 13px; -fx-font-weight: 700; -fx-alignment: center; -fx-text-fill: #1d4ed8;");
        fBoleta.getChildren().addAll(lBolBox, txtNumBoleta);

        grid2.add(fMonto, 0, 0);
        grid2.add(fMetodo, 1, 0);
        grid2.add(fBoleta, 0, 1);
        academia.ui.ResponsiveForms.adaptar(grid2, 620, false);
        sec2.getChildren().addAll(lblSec2, grid2, new YapeQrPane(rbYape));

        // Footer botones
        Separator sepFoot = new Separator();
        HBox foot = new HBox(12);
        foot.setAlignment(Pos.CENTER_RIGHT);

        Button btnCancelar = new Button("Cancelar");
        btnCancelar.getStyleClass().addAll("button", "btn-secondary");
        btnCancelar.setOnAction(e -> {
            if (onVolver != null) onVolver.run();
        });

        Button btnGuardar = new Button("Guardar y generar nota de venta", Iconos.crear("check", 16, "white"));
        btnGuardar.getStyleClass().addAll("button", "btn-primary");
        btnGuardar.setStyle("-fx-padding: 8px 20px; -fx-font-size: 13px;");
        btnGuardar.setOnAction(e -> procesarGuardar());

        foot.getChildren().addAll(btnCancelar, btnGuardar);

        cardForm.getChildren().addAll(sec1, sec2, sepFoot, foot);
        getChildren().addAll(cabecera, cardForm);

        // Sin preselección inicial — el admin debe buscar y elegir manualmente
        // (El campo cbAlumno comienza vacío/nulo para evitar cobros accidentales)
    }

    private void procesarGuardar() {
        Alumno al = cbAlumno.getValue();
        if (al == null) {
            new Alert(Alert.AlertType.WARNING, "Debe seleccionar un alumno matriculado.").showAndWait();
            return;
        }

        Matricula mat = cbMatricula.getValue();
        if (mat == null) {
            new Alert(Alert.AlertType.WARNING, "El alumno no tiene una matrícula seleccionada.").showAndWait();
            return;
        }

        BigDecimal monto;
        try {
            monto = new BigDecimal(txtMonto.getText().trim());
            if (monto.compareTo(BigDecimal.ZERO) <= 0) {
                throw new NumberFormatException();
            }
        } catch (Exception ex) {
            new Alert(Alert.AlertType.ERROR, "Ingrese un monto válido mayor a 0.").showAndWait();
            return;
        }

        if (saldoActual.compareTo(BigDecimal.ZERO) > 0 && monto.compareTo(saldoActual) > 0) {
            new Alert(Alert.AlertType.WARNING, "El monto a pagar no puede ser mayor al saldo pendiente (" + UIComponents.formatMoney(saldoActual) + ").").showAndWait();
            return;
        }

        String nomAlumno = al.nombreCompleto();
        String codAlumno = al.codigo();

        String metodo = rbYape.isSelected() ? "Yape" : "Efectivo";
        String numBoleta = txtNumBoleta.getText();
        Pago nuevoPago = new Pago(
                codAlumno,
                nomAlumno,
                txtConcepto.getText(),
                metodo,
                numBoleta,
                monto,
                "Pagado",
                LocalDate.now()
        );

        // Si el pago no llega a la base, el usuario tiene que enterarse: antes
        // se daba por cobrado en pantalla y no existia en la base de datos.
        try {
            pagoService.registrarPago(nuevoPago);
        } catch (RuntimeException error) {
            new Alert(Alert.AlertType.ERROR,
                    "No se pudo registrar el pago. " + error.getMessage()).showAndWait();
            return;
        }

        if (onPagoGenerado != null) {
            onPagoGenerado.accept(nuevoPago);
        }
    }
}
