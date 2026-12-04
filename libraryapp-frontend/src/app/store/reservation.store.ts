import { httpResource } from "@angular/common/http";
import { inject, Service } from "@angular/core";
import { Reservation } from "../model/reservation";
import { ReservationService } from "../services/reservation.service";

// Se provee por ruta/componente: cada visita hace una carga nueva
@Service({ autoProvided: false })
export class ReservationStore {

    private readonly reservationService = inject(ReservationService);

    readonly reservationsResource = httpResource<Reservation[]>(() => this.reservationService.resourceUrl, { defaultValue: [] });

    readonly $reservations = this.reservationsResource.value;
    readonly $loading = this.reservationsResource.isLoading;
    readonly $error = this.reservationsResource.error;

    reload() {
        this.reservationsResource.reload();
    }
}
