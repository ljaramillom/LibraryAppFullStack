import { Routes } from '@angular/router';
import { LayoutComponent } from './layout/layout.component';

export const routes: Routes = [
  {
    path: '',
    component: LayoutComponent,
    children: [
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
      // Temporal: book-crud cambia la redirección a 'books'
      { path: '', pathMatch: 'full', redirectTo: 'categories' },
    ],
  },
  { path: '**', redirectTo: '' },
];
