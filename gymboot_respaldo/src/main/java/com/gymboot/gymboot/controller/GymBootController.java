package com.gymboot.gymboot.controller;

import com.gymboot.gymboot.service.GymBootService;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class GymBootController {

    private final GymBootService service;

    public GymBootController(GymBootService service) {
        this.service = service;
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> iniciarSesion(@RequestParam String username,
        @RequestParam String password) {
        Map<String, Object> usuario = service.validarLogin(username, password);
        Map<String, Object> respuesta = new HashMap<>();
        if (usuario == null) {
            respuesta.put("estado", "ERROR");
            respuesta.put("mensaje", "Usuario o contraseña incorrectos, o cuenta inactiva.");
            return ResponseEntity.status(401).body(respuesta);
        }
        respuesta.put("estado", "OK");
        respuesta.put("usuario", usuario);
        return ResponseEntity.ok(respuesta);
    }

    // ==================== VISTAS Y CATÁLOGOS ====================

    @GetMapping("/clientes")
    public ResponseEntity<List<Map<String,Object>>> listarClientes() {
        return ResponseEntity.ok(service.obtenerClientes());
    }

    @GetMapping("/clases")
    public ResponseEntity<List<Map<String,Object>>> listarClases() {
        return ResponseEntity.ok(service.obtenerClases());
    }

    @GetMapping("/empleados")
    public ResponseEntity<List<Map<String,Object>>> listarEmpleadosUsuarios() {
        return ResponseEntity.ok(service.obtenerEmpleadosUsuarios());
    }

    @GetMapping("/bitacora")
    public ResponseEntity<List<Map<String,Object>>> listarBitacora() {
        return ResponseEntity.ok(service.obtenerBitacora());
    }

    @GetMapping("/catalogos")
    public ResponseEntity<Map<String, Object>> obtenerCatalogos() {
        Map<String, Object> cat = new HashMap<>();
        cat.put("planes", service.obtenerPlanes());
        cat.put("metodos", service.obtenerMetodosPago());
        cat.put("puestos", service.obtenerPuestos());
        cat.put("roles", service.obtenerRoles());
        return ResponseEntity.ok(cat);
    }

    //  FUNCIONES Y SET 

    @GetMapping("/clientes/{id}/al-corriente")
    public ResponseEntity<Map<String,Object>> verificarAlCorriente(@PathVariable int id) {
        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("id_cliente", id);
        respuesta.put("al_corriente", service.verificarClienteAlCorriente(id));
        return ResponseEntity.ok(respuesta);
    }

    @GetMapping("/clases/{id}/cupo")
    public ResponseEntity<Map<String,Object>> consultarCupo(@PathVariable int id) {
        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("id_clase", id);
        respuesta.put("lugares_disponibles", service.obtenerCupoDisponible(id));
        return ResponseEntity.ok(respuesta);
    }

    @GetMapping("/cotizar")
    public ResponseEntity<Map<String,Object>> cotizarMembresia(@RequestParam int idPlan, @RequestParam int meses) {
        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("id_plan", idPlan);
        respuesta.put("meses", meses);
        respuesta.put("total_a_pagar", service.calcularTotalMembresia(idPlan, meses));
        return ResponseEntity.ok(respuesta);
    }

    @GetMapping("/membresias/por-vencer")
    public ResponseEntity<List<Map<String,Object>>> listarPorVencer(@RequestParam(defaultValue = "15") int dias) {
        return ResponseEntity.ok(service.obtenerMembresiasPorVencer(dias));
    }

    @GetMapping("/reportes/directorio")
    public ResponseEntity<List<Map<String,Object>>> reporteDirectorioUnion() {
        return ResponseEntity.ok(service.obtenerDirectorioGeneral());
    }

    @GetMapping("/reportes/cumplidos")
    public ResponseEntity<List<Map<String,Object>>> reporteCumplidosIntersect() {
        return ResponseEntity.ok(service.obtenerClientesAlCorrienteYAsistieronHoy());
    }

    @GetMapping("/reportes/deudores")
    public ResponseEntity<List<Map<String,Object>>> reporteDeudoresExcept() {
        return ResponseEntity.ok(service.obtenerClientesActivosDeudores());
    }

    // ==================== OPERACIONES DE NEGOCIO ====================

    @PostMapping("/clientes/registrar")
    public ResponseEntity<Map<String,Object>> registrarCliente(@RequestParam String nombre, @RequestParam String primerAp, @RequestParam(defaultValue = "") String segundoAp,
        @RequestParam String fechaNac, @RequestParam String correo, @RequestParam String telefono) {
        Map<String, Object> respuesta = new HashMap<>();
        try {
            service.registrarCliente(nombre, primerAp, segundoAp, fechaNac, correo, telefono);
            respuesta.put("mensaje", "Socio inscrito exitosamente");
            return ResponseEntity.ok(respuesta);
        } catch (DataAccessException e) {
            respuesta.put("error", e.getMostSpecificCause().getMessage());
            return ResponseEntity.badRequest().body(respuesta);
        }
    }

    @PostMapping("/usuarios/registrar")
    public ResponseEntity<Map<String,Object>> registrarEmpleado(@RequestParam String nombre, @RequestParam String primerAp, @RequestParam(defaultValue = "") String segundoAp,
        @RequestParam String fechaNac, @RequestParam String correo, @RequestParam int idPuesto, @RequestParam String username, @RequestParam String password,
        @RequestParam int idRol) {
        Map<String, Object> respuesta = new HashMap<>();
        try {
            service.registrarEmpleadoConUsuario(nombre, primerAp, segundoAp, fechaNac, correo, idPuesto, username, password, idRol);
            respuesta.put("mensaje", "Colaborador y cuenta de acceso creados correctamente");
            return ResponseEntity.ok(respuesta);
        } catch (DataAccessException e) {
            respuesta.put("error", e.getMostSpecificCause().getMessage());
            return ResponseEntity.badRequest().body(respuesta);
        }
    }

    @PostMapping("/pagos/registrar")
    public ResponseEntity<Map<String,Object>> registrarPago(@RequestParam int idCliente, @RequestParam(defaultValue = "0") int idMembresia, @RequestParam int idPlan,
        @RequestParam int idMetodo, @RequestParam String referencia, @RequestParam BigDecimal monto, @RequestParam int meses, @RequestParam String mesCubierto) {
        Map<String, Object> respuesta = new HashMap<>();
        try {
            service.registrarPago(idCliente, idMembresia, idPlan, idMetodo, referencia, monto, meses, mesCubierto);
            respuesta.put("mensaje", "Cobro registrado. La membresía y el estado del socio fueron actualizados");
            return ResponseEntity.ok(respuesta);
        } catch (DataAccessException e) {
            respuesta.put("error", e.getMostSpecificCause().getMessage());
            return ResponseEntity.badRequest().body(respuesta);
        }
    }

    @PostMapping("/usuarios/password")
    public ResponseEntity<Map<String,Object>> restablecerPassword(@RequestParam String username, @RequestParam String nuevaPassword) {
        Map<String, Object> respuesta = new HashMap<>();
        try {
            service.restablecerPassword(username, nuevaPassword);
            respuesta.put("mensaje", "Contraseña actualizada correctamente");
            return ResponseEntity.ok(respuesta);
        } catch (DataAccessException e) {
            respuesta.put("error", e.getMostSpecificCause().getMessage());
            return ResponseEntity.badRequest().body(respuesta);
        }
    }

    @PostMapping("/usuarios/baja")
    public ResponseEntity<Map<String,Object>> darBajaEmpleado(@RequestParam int idEmpleadoBaja, @RequestParam int idEmpleadoReemplazo) {
        Map<String, Object> respuesta = new HashMap<>();
        try {
            service.darBajaEmpleado(idEmpleadoBaja, idEmpleadoReemplazo);
            respuesta.put("mensaje", "Clases reasignadas y cuenta del colaborador desactivada");
            return ResponseEntity.ok(respuesta);
        } catch (DataAccessException e) {
            respuesta.put("error", e.getMostSpecificCause().getMessage());
            return ResponseEntity.badRequest().body(respuesta);
        }
    }

    @PostMapping("/asistencias/registrar")
    public ResponseEntity<Map<String,Object>> registrarAsistencia(@RequestParam int idCliente, @RequestParam int idClase) {
        Map<String, Object> respuesta = new HashMap<>();
        try {
            service.registrarAsistencia(idCliente, idClase);
            respuesta.put("mensaje", "Entrada registrada correctamente");
            return ResponseEntity.ok(respuesta);
        } catch (DataAccessException e) {
            respuesta.put("error", e.getMostSpecificCause().getMessage());
            return ResponseEntity.badRequest().body(respuesta);
        }
    }
}