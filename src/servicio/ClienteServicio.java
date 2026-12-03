package servicio;

import dao.ClienteDAO;
import excepciones.BancoException;
import java.sql.SQLException;
import java.util.List;
import modelo.Cliente;
import modelo.EstadoCliente;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ClienteServicio {
    private static final Logger logger = LogManager.getLogger(ClienteServicio.class);
    private final ClienteDAO clienteDAO;
    
    public ClienteServicio() {
        this.clienteDAO = new ClienteDAO();
    }
    
    // validaciones
    public String validar(Cliente cliente) {
        if (cliente == null){
            return "Cliente no puede ser nulo.";
        }
        
        if (cliente.getDui() == null || cliente.getDui().trim().isEmpty()){
            return "El número de DUI es obligatorio.";
        }
        
        if (!cliente.getDui().matches("^[0-9]{8}-[0-9]{1}$")){
            return "El formato del DUI es inválido.";
        }
        
        if(cliente.getNombre() == null || cliente.getNombre().trim().isEmpty()){
            return "El nombre completo es obligatorio.";
        }
        
        if (cliente.getTelefono() == null || cliente.getTelefono().trim().isEmpty()){
            return "El número de teléfono es obligatorio.";
        }
        
        if (!cliente.getTelefono().matches("^[0-9]{4}-[0-9]{4}$")) {
            return "El teléfono debe tener el formato ####-####.";
        }
        
        if (cliente.getCorreo() == null || cliente.getCorreo().trim().isEmpty()) {
            return "El correo electrónico es obligatorio.";
        }
        
        if (!cliente.getCorreo().matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            return "El formato del correo electrónico es inválido.";
        }
        
        if (cliente.getDireccion() == null || cliente.getDireccion().trim().isEmpty()){
            return "La dirección es obligatoria.";
        }
        
        return null;
    }
    
    // registrar nuevo cliente
    public String registrar(Cliente cliente) throws BancoException {
        
        try {
        String errorValidacion = validar(cliente);
        if(errorValidacion != null){
            logger.warn("Registro de cliente rechazado: {}", errorValidacion);
            return errorValidacion;
        }
        
        // por defecto asignamos ACTIVO
        if (cliente.getEstado() == null) {
            cliente.setEstado(EstadoCliente.ACTIVO);
        }
        
        // verificar dui no repetido
        
        if(clienteDAO.buscarPorDui(cliente.getDui()) != null){
            logger.warn("Registro de cliente rechazado: DUI duplicado ({}).", cliente.getDui());
            return "El número de DUI ya se encuentra registrado en el sistema.";
        }
        
        // correo no repetido
        if (clienteDAO.buscarPorCorreo(cliente.getCorreo()) != null) {
            logger.warn("Registro de cliente rechazado: correo duplicado ({}).", cliente.getCorreo());
            return "El correo electrónico ya se encuentra registrado por otro cliente.";
        }
        
        clienteDAO.insertar(cliente);
        logger.info("Cliente registrado exitosamente | DUI: {} | Nombre: {}", cliente.getDui(), cliente.getNombre());
        return null;
    }catch (SQLException ex) {
            logger.error("Error SQL o de conexión con la BD al registrar cliente: {}", ex.getMessage(), ex);
            throw new BancoException("Error de conexión con la base de datos al registrar el cliente.");
        }
    }
    
    // modificar cliente existente
    public String modificar(Cliente cliente) throws BancoException {
        
        try {
        String errorValidacion = validar(cliente);
        if(errorValidacion != null) {
            logger.warn("Actualización de cliente rechazada: {}", errorValidacion);
                return errorValidacion;
            }
        
        if (cliente.getEstado() == null) {
            return "El estado del cliente es obligatorio.";
        }
        
        // verificar si dui pertenece a otro cliente
        Cliente clienteConMismoDui = clienteDAO.buscarPorDui(cliente.getDui());
        
        if (clienteConMismoDui != null && clienteConMismoDui.getCodigoCliente() != cliente.getCodigoCliente()) {
            logger.warn("Actualización rechazada: DUI {} pertenece a otro cliente.", cliente.getDui());
            return "El DUI ingresado ya pertenece a otro cliente registrado.";
        }
        
        Cliente clienteConMismoCorreo = clienteDAO.buscarPorCorreo(cliente.getCorreo());
        if (clienteConMismoCorreo != null && clienteConMismoCorreo.getCodigoCliente() != cliente.getCodigoCliente()) {
            logger.warn("Actualización rechazada: correo {} pertenece a otro cliente.", cliente.getCorreo());
            return "El correo electrónico ya pertenece a otro cliente registrado.";
        }

        if (!clienteDAO.actualizar(cliente)) {
            logger.warn("No se encontró el cliente código {} para actualizar.", cliente.getCodigoCliente());
            return "No se pudo actualizar el registro del cliente.";
        }        
            logger.info("Cliente actualizado | Código: {} | DUI: {} | Estado: {}",
                    cliente.getCodigoCliente(), cliente.getDui(), cliente.getEstado());
        return null;
    }
        catch (SQLException ex) {
            logger.error("Error SQL o de conexión con la BD al actualizar cliente: {}", ex.getMessage(), ex);
            throw new BancoException("Error de conexión con la base de datos al actualizar el cliente.");
        }
    }
    
    // cambiar estado cliente
    public String cambiarEstado(int codigoCliente, EstadoCliente nuevoEstado) throws BancoException {
        try {
            boolean cambiado = clienteDAO.cambiarEstado(codigoCliente, nuevoEstado);
            if (!cambiado) {
                logger.warn("Cambio de estado fallido para cliente código {}.", codigoCliente);
                return "No se pudo cambiar el estado del cliente.";
            }
            logger.info("Estado de cliente código {} actualizado a {}.", codigoCliente, nuevoEstado);
            return null;
        } catch (SQLException ex) {
            logger.error("Error SQL o de conexión con la BD al cambiar estado del cliente {}: {}", codigoCliente, ex.getMessage(), ex);
            throw new BancoException("Error de conexión con la base de datos al cambiar el estado del cliente.");
        }        
    }
    
    // listar clientes
    public List<Cliente> listarClientes() throws BancoException {
        try {
            return clienteDAO.listar();
        } catch (SQLException ex) {
            logger.error("Error SQL o de conexión con la BD al listar clientes: {}", ex.getMessage(), ex);
            throw new BancoException("Error de conexión con la base de datos al consultar los clientes.");
        }
    }
    
    // buscar por codigo
    public Cliente buscarPorCodigo(int codigoCliente) throws BancoException {
        try {
            return clienteDAO.buscarPorCodigo(codigoCliente);
        } catch (SQLException ex) {
            logger.error("Error SQL o de conexión con la BD al buscar cliente código {}: {}", codigoCliente, ex.getMessage(), ex);
            throw new BancoException("Error de conexión con la base de datos al buscar el cliente.");
        }
    }
}