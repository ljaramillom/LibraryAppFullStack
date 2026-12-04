import { Service } from '@angular/core';
import { environment } from '../../environments/environment.development';
import { Reservation } from '../model/reservation';
import { GenericService } from './generic.service';

@Service()
export class ReservationService extends GenericService<Reservation> {

    url: string = `${environment.HOST}/v1/reservations`;

}
