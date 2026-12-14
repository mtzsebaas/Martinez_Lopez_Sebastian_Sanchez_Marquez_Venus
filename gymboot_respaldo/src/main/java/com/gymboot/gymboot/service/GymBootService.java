package com.gymboot.gymboot.service;

import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
public class GymBootService {

    private final JdbcTemplate jdbcTemplate;

    public GymBootService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // ==================== LOGIN ====================

    public Map<String, Object> validarLogin(String username, String password) {
        String sql = "SELECT u.username, u.estado, u.id_empleado, r.nombre_rol, " + "p.nombre || ' ' || p.primer_apellido AS nombre_completo " + "FROM seguridad.usuario u " +
        "INNER JOIN seguridad.rol r ON u.id_rol = r.id_rol " + "INNER JOIN procesos.persona p ON u.id_empleado = p.id_persona " + "WHERE u.username = LOWER(TRIM(?)) AND u.password = ? AND u.estado = 'ACTIVO';";
        List<Map<String, Object>> resultado = jdbcTemplate.queryForList(sql, username, password);
        return resultado.isEmpty() ? null : resultado.get(0);
    }

    // ==================== VISTAS Y CATÁLOGOS ====================

    public List<Map<String, Object>> obtenerClientes() {
        return jdbcTemplate.queryForList("SELECT * FROM procesos.vista_clientes_estado;");
    }

    public List<Map<String, Object>> obtenerClases() {
        return jdbcTemplate.queryForList("SELECT * FROM procesos.vista_resumen_clases;");
    }

    public List<Map<String, Object>> obtenerEmpleadosUsuarios() {
        return jdbcTemplate.queryForList("SELECT * FROM seguridad.vw_empleados_usuarios;");
    }

    public List<Map<String, Object>> obtenerBitacora() {
        return jdbcTemplate.queryForList("SELECT * FROM seguridad.bitacora_usuario ORDER BY fecha DESC LIMIT 20;");
    }

    public List<Map<String, Object>> obtenerPlanes() {
        return jdbcTemplate.queryForList("SELECT id_plan, nombre, descripcion, precio_mes FROM procesos.plan_membresia ORDER BY id_plan;");
    }

    public List<Map<String, Object>> obtenerMetodosPago() {
        return jdbcTemplate.queryForList("SELECT id_metodo, nombre FROM procesos.metodo_pago ORDER BY id_metodo;");
    }

    public List<Map<String, Object>> obtenerPuestos() {
        return jdbcTemplate.queryForList("SELECT id_puesto, nombre FROM procesos.puesto ORDER BY id_puesto;");
    }

    public List<Map<String, Object>> obtenerRoles() {
        return jdbcTemplate.queryForList("SELECT id_rol, nombre_rol FROM seguridad.rol ORDER BY id_rol;");
    }

    //  FUNCIONES DE BASE DE DATOS 

    public Boolean verificarClienteAlCorriente(int idCliente) {
        return jdbcTemplate.queryForObject("SELECT procesos.fn_cliente_al_corriente(?);", Boolean.class, idCliente);
    }

    public Integer obtenerCupoDisponible(int idClase) {
        return jdbcTemplate.queryForObject("SELECT procesos.fn_cupo_disponible(?);", Integer.class, idClase);
    }
    

    public BigDecimal calcularTotalMembresia(int idPlan, int meses) {
        return jdbcTemplate.queryForObject("SELECT procesos.fn_calcular_total_membresia(?, ?);", BigDecimal.class, idPlan, meses);
    }

    public List<Map<String,Object>> obtenerMembresiasPorVencer(int diasLimite) {
        return jdbcTemplate.queryForList("SELECT * FROM procesos.fn_membresias_por_vencer(?);", diasLimite);
    }

    // *********** PROCEDIMIENTOS Y TRANSACCIONES 

    @Transactional
    public void registrarCliente(String nombre, String primerAp, String segundoAp,
                                 String fechaNac, String correo, String telefono) {
        String sql = "CALL procesos.sp_registrar_cliente(?, ?, ?, ?::date, ?, ?);";
        jdbcTemplate.update(sql, nombre, primerAp, segundoAp, fechaNac, correo, telefono);
    }

    @Transactional

    public void registrarPago(int idCliente, int idMembresia, int idPlan, int idMetodo,
                              String referencia, BigDecimal monto, int meses, String mesCubierto) {
        String sql = "CALL procesos.sp_registrar_pago(?, ?, ?, ?, ?, ?, ?, ?::date);";
        jdbcTemplate.update(sql, idCliente, idMembresia, idPlan, idMetodo, referencia, monto, meses, mesCubierto + "-01");
    }
        @Transactional
    public void registrarEmpleadoConUsuario(String nombre, String primerAp, String segundoAp,
                                            String fechaNac, String correo, int idPuesto,
                                            String username, String password, int idRol) {
        String sql = "CALL seguridad.sp_registrar_empleado_con_usuario(?, ?, ?, ?::date, ?, ?, ?, ?, ?);";
        jdbcTemplate.update(sql, nombre, primerAp, segundoAp, fechaNac, correo, idPuesto, username, password, idRol);
    }

    @Transactional
    public void restablecerPassword(String username, String nuevaPassword) {
        String sql = "CALL seguridad.sp_restablecer_password(?, ?);";
        jdbcTemplate.update(sql, username, nuevaPassword);
    }

    @Transactional
    public void darBajaEmpleado(int idEmpleadoBaja, int idEmpleadoReemplazo) {
        String sql = "CALL seguridad.sp_dar_baja_empleado(?, ?);";
        jdbcTemplate.update(sql, idEmpleadoBaja, idEmpleadoReemplazo);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)//transaccion serializable
    //cuando el trigger ejecuta el raise exception se ejecuta el rollback automatico
    public void registrarAsistencia(int idCliente, int idClase) {
        String sql = "INSERT INTO procesos.asistencia (id_cliente, id_clase) VALUES (?, ?);";
        jdbcTemplate.update(sql, idCliente, idClase);
    }

    //  CONSULTAS CON OPERADORES SET 
    public List<Map<String,Object>> obtenerDirectorioGeneral() {
        //http://localhost:8080/api/reportes/directorio
        String sql = "SELECT p.id_persona, 'CLIENTE' AS tipo, p.nombre || ' ' || p.primer_apellido AS nombre_completo, p.correo " +
                     "FROM procesos.persona p INNER JOIN procesos.cliente c ON p.id_persona = c.id_persona " +
                     "UNION ALL " +
                     "SELECT p.id_persona, 'EMPLEADO' AS tipo, p.nombre || ' ' || p.primer_apellido AS nombre_completo, p.correo " +
                     "FROM procesos.persona p INNER JOIN procesos.empleado e ON p.id_persona = e.id_persona;";
        return jdbcTemplate.queryForList(sql);
    }

    public List<Map<String,Object>> obtenerClientesAlCorrienteYAsistieronHoy() {
        String sql = "SELECT id_persona AS id_cliente FROM procesos.cliente WHERE procesos.fn_cliente_al_corriente(id_persona) " +
                "INTERSECT " +
                "SELECT id_cliente FROM procesos.asistencia WHERE fecha_hora_entrada::DATE = CURRENT_DATE;";
        return jdbcTemplate.queryForList(sql);
    }//clasesaforoxasistencia

    public List<Map<String,Object>> obtenerClientesActivosDeudores() {
        String sql = "SELECT id_persona FROM procesos.cliente WHERE estado = 'ACTIVO' " +
                "EXCEPT " +
                "SELECT id_persona FROM procesos.cliente WHERE procesos.fn_cliente_al_corriente(id_persona);";
        return jdbcTemplate.queryForList(sql);
    }
}