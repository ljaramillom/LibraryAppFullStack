import { Routes } from '@angular/router';
import { LayoutComponent } from './layout/layout.component';

export const routes: Routes = [
  {
    path: '',
    component: LayoutComponent,
    children: [
      {
        path: 'books',
        title: 'Libros · Biblioteca',
        loadComponent: () => import('./pages/book/book.component').then((m) => m.BookComponent),
      },
      {
        path: 'categories',
        title: 'Categorías · Biblioteca',
        loadComponent: () => import('./pages/category/category.component').then((m) => m.CategoryComponent),
      },
      {
        path: 'clients',
        title: 'Clientes · Biblioteca',
        loadComponent: () => import('./pages/client/client.component').then((m) => m.ClientComponent),
      },
      {
        path: 'reservations',
        title: 'Reservas · Biblioteca',
        loadComponent: () =>
          import('./pages/reservation/reservation-list/reservation-list.component').then((m) => m.ReservationListComponent),
      },
      {
        path: 'reservations/new',
        title: 'Nueva reserva · Biblioteca',
        loadComponent: () =>
          import('./pages/reservation/reservation-new/reservation-new.component').then((m) => m.ReservationNewComponent),
      },
      // Libros es la pantalla de inicio
      { path: '', pathMatch: 'full', redirectTo: 'books' },
    ],
  },
  { path: '**', redirectTo: '' },
];
