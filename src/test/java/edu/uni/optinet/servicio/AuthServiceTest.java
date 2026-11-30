package edu.uni.optinet.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import edu.uni.optinet.datos.UsuarioDAO;
import edu.uni.optinet.modelo.EstadoCuenta;
import edu.uni.optinet.modelo.Rol;
import edu.uni.optinet.modelo.Usuario;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String CLAVE = "OptiNet2026*";
    private static String hashClave;

    @Mock
    private UsuarioDAO usuarioDAO;

    private AuthService authService;

    @BeforeAll
    static void generarHash() {
        hashClave = AuthService.generarHash(CLAVE);
    }

    @BeforeEach
    void setUp() {
        authService = new AuthService(usuarioDAO, "PC-PRUEBA");
    }

    @AfterEach
    void limpiarSesion() {
        Sesion.cerrar();
    }

    private Usuario usuario(boolean bloqueado, boolean activo) {
        Usuario u = new Usuario(1, "noc01", "Lucía Paredes", Rol.INGENIERO_NOC);
        u.setPasswordHash(hashClave);
        u.setBloqueado(bloqueado);
        u.setActivo(activo);
        return u;
    }

    @Test
    @DisplayName("Credenciales correctas: inicia sesión y registra el acceso exitoso")
    void loginCorrecto() throws Exception {
        Usuario u = usuario(false, true);
        when(usuarioDAO.buscarPorNombreUsuario("noc01")).thenReturn(Optional.of(u));
        when(usuarioDAO.registrarIntento("noc01", true, "PC-PRUEBA")).thenReturn(new EstadoCuenta(0, false));

        ResultadoLogin r = authService.autenticar(" noc01 ", CLAVE);

        assertTrue(r.esExitoso());
        assertSame(u, r.usuario());
        assertSame(u, Sesion.usuarioRequerido());
        verify(usuarioDAO).registrarIntento("noc01", true, "PC-PRUEBA");
    }

    @Test
    @DisplayName("Contraseña incorrecta: mensaje genérico y no inicia sesión")
    void claveIncorrecta() throws Exception {
        when(usuarioDAO.buscarPorNombreUsuario("noc01")).thenReturn(Optional.of(usuario(false, true)));
        when(usuarioDAO.registrarIntento("noc01", false, "PC-PRUEBA")).thenReturn(new EstadoCuenta(1, false));

        ResultadoLogin r = authService.autenticar("noc01", "otraClave");

        assertEquals(ResultadoLogin.Tipo.CREDENCIALES_INVALIDAS, r.tipo());
        assertEquals(ResultadoLogin.MSG_INVALIDO, r.mensaje());
        assertTrue(Sesion.usuario().isEmpty());
    }

    @Test
    @DisplayName("Tercer intento fallido: la cuenta queda bloqueada")
    void tercerIntentoBloquea() throws Exception {
        when(usuarioDAO.buscarPorNombreUsuario("noc01")).thenReturn(Optional.of(usuario(false, true)));
        when(usuarioDAO.registrarIntento("noc01", false, "PC-PRUEBA")).thenReturn(new EstadoCuenta(3, true));

        ResultadoLogin r = authService.autenticar("noc01", "otraClave");

        assertEquals(ResultadoLogin.Tipo.BLOQUEADO, r.tipo());
        assertEquals(ResultadoLogin.MSG_BLOQUEADO, r.mensaje());
    }

    @Test
    @DisplayName("Cuenta bloqueada: no entra aunque la contraseña sea correcta")
    void cuentaBloqueadaNoEntra() throws Exception {
        when(usuarioDAO.buscarPorNombreUsuario("noc01")).thenReturn(Optional.of(usuario(true, true)));

        ResultadoLogin r = authService.autenticar("noc01", CLAVE);

        assertEquals(ResultadoLogin.Tipo.BLOQUEADO, r.tipo());
        assertFalse(r.esExitoso());
        verify(usuarioDAO).registrarIntento("noc01", false, "PC-PRUEBA");
    }

    @Test
    @DisplayName("Usuario inexistente: mismo mensaje que contraseña incorrecta")
    void usuarioInexistente() throws Exception {
        when(usuarioDAO.buscarPorNombreUsuario("fantasma")).thenReturn(Optional.empty());

        ResultadoLogin r = authService.autenticar("fantasma", CLAVE);

        assertEquals(ResultadoLogin.Tipo.CREDENCIALES_INVALIDAS, r.tipo());
        assertEquals(ResultadoLogin.MSG_INVALIDO, r.mensaje());
        verify(usuarioDAO).registrarIntento("fantasma", false, "PC-PRUEBA");
    }

    @Test
    @DisplayName("Usuario inactivo: no puede iniciar sesión")
    void usuarioInactivo() throws Exception {
        when(usuarioDAO.buscarPorNombreUsuario("noc01")).thenReturn(Optional.of(usuario(false, false)));

        ResultadoLogin r = authService.autenticar("noc01", CLAVE);

        assertEquals(ResultadoLogin.Tipo.CREDENCIALES_INVALIDAS, r.tipo());
    }

    @Test
    @DisplayName("Campos vacíos: no consulta la base de datos")
    void camposVacios() throws Exception {
        assertEquals(ResultadoLogin.Tipo.DATOS_INCOMPLETOS, authService.autenticar("", CLAVE).tipo());
        assertEquals(ResultadoLogin.Tipo.DATOS_INCOMPLETOS, authService.autenticar("noc01", "").tipo());
        assertEquals(ResultadoLogin.Tipo.DATOS_INCOMPLETOS, authService.autenticar(null, null).tipo());
        verify(usuarioDAO, never()).buscarPorNombreUsuario(anyString());
        verify(usuarioDAO, never()).registrarIntento(anyString(), anyBoolean(), eq("PC-PRUEBA"));
    }

    @Test
    @DisplayName("El hash generado usa BCrypt con costo 12")
    void hashCosto12() {
        assertTrue(hashClave.startsWith("$2a$12$"));
    }
}
