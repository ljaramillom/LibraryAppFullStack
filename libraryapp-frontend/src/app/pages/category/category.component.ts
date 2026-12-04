import { Component, inject } from '@angular/core';
import { CategoryService } from '../../services/category.service';
import { CategoryStore } from '../../store/category.store';

@Component({
  imports: [],
  selector: 'app-category',
  styleUrl: './category.component.css',
  templateUrl: './category.component.html',
})
export class CategoryComponent {

  private readonly categoryService = inject(CategoryService);
  private readonly categoryStore = inject(CategoryStore);
  protected $categories = this.categoryStore.$categories;

  ngOnInit(): void {
    this.categoryService.findAll().subscribe(data => console.log(data))
  }
}
