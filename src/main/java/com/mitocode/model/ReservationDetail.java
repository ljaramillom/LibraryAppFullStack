package com.mitocode.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@Entity
@Table(name = "reservation_detail", uniqueConstraints = @UniqueConstraint(
        name = "uk_reservation_detail_reservation_book",
        columnNames = {"id_reservation", "id_book"}))
public class ReservationDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Integer idDetail;

    // ON DELETE CASCADE en la base: borrar la reserva elimina sus detalles
    @ManyToOne
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "id_reservation", nullable = false, foreignKey = @ForeignKey(name = "fk_reservation_detail_reservation"))
    private Reservation reservation;

    // Sin ON DELETE: PostgreSQL aplica NO ACTION (equivale a restrict en la práctica)
    @ManyToOne
    @JoinColumn(name = "id_book", nullable = false, foreignKey = @ForeignKey(name = "fk_reservation_detail_book"))
    private Book book;
}
