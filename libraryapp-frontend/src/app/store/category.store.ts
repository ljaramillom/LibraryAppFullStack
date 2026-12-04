import { httpResource } from "@angular/common/http";
import { inject, Service } from "@angular/core";
import { Category } from "../model/category";
import { CategoryService } from "../services/category.service";

@Service({ autoProvided: false })
export class CategoryStore {

    private readonly categoryService = inject(CategoryService);

    readonly categoriesResource = httpResource<Category[]>(() => this.categoryService.resourceUrl, { defaultValue: [] });

    readonly $categories = this.categoriesResource.value;
    readonly $loading = this.categoriesResource.isLoading;
    readonly $error = this.categoriesResource.error;

    reload() {
        this.categoriesResource.reload();
    }
}