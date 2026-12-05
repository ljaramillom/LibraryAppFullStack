import { Service } from '@angular/core';
import { environment } from '../../environments/environment';
import { Client } from '../model/client';
import { GenericService } from './generic.service';

@Service()
export class ClientService extends GenericService<Client> {

    url: string = `${environment.HOST}/v1/clients`;

}
