package com.cineflix.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cineflix.entity.Asiento;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;

@Service
public class AsientoFuncionService {


    @PersistenceContext
    private EntityManager entityManager;

    // ✅ Incluye ocupados confirmados + bloqueos temporales
    public List<Asiento> obtenerAsientosOcupadosPorFuncion(Integer idFuncion) {
        String sql = """
            SELECT DISTINCT a.id_asiento, a.fila, a.columna, a.tipo
            FROM Asiento a
            JOIN (
                SELECT id_asiento FROM AsientoFuncion WHERE id_funcion = ? AND ocupado = 1
                UNION
                SELECT id_asiento FROM ReservaTemporal WHERE id_funcion = ?
            ) bloqueados ON a.id_asiento = bloqueados.id_asiento
        """;

       Query query = entityManager.createNativeQuery(sql);
        query.setParameter(1, idFuncion);
        query.setParameter(2, idFuncion);

        List<?> resultados = query.getResultList();

        return resultados.stream()
                .map(Object[].class::cast)
                .map(r -> {
                    Asiento asiento = new Asiento();
                    // Los números desde JDBC suelen venir como Number (BigInteger, BigDecimal, Integer...)
                    asiento.setId_asiento(((Number) r[0]).intValue());

                    // La columna de fila puede venir como Character o String
                    Object filaObj = r[1];
                    char fila = '\0';
                    if (filaObj != null) {
                        if (filaObj instanceof Character character) {
                            fila = character;
                        } else {
                            String s = filaObj.toString();
                            if (!s.isEmpty()) fila = s.charAt(0);
                        }
                    }
                    asiento.setFila(fila);

                    asiento.setColumna(((Number) r[2]).intValue());
                    asiento.setTipo(r[3] == null ? null : r[3].toString());
                    return asiento;
                })
                .toList();
    }

    @Transactional
    public void ocuparAsientos(Integer idFuncion, String asientosCSV) {
        Query query = entityManager.createNativeQuery("EXEC ocupar_asientos_funcion ?, ?");
        query.setParameter(1, idFuncion);
        query.setParameter(2, asientosCSV);
        query.executeUpdate();
    }
}
