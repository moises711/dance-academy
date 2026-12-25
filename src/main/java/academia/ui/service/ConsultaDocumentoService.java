package academia.ui.service;

import academia.ui.model.Models.ResultadoDni;
import academia.ui.model.Models.ResultadoRuc;

public interface ConsultaDocumentoService {
    ResultadoDni consultarDni(String dni);
    ResultadoRuc consultarRuc(String ruc);
}
