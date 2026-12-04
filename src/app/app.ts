import { Component, signal } from '@angular/core';
import { CategoryComponent } from './pages/category/category.component';

@Component({
  imports: [CategoryComponent],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  protected readonly title = signal('libraryapp-frontend');
}
