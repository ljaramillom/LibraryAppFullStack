import { httpResource } from "@angular/common/http";
import { inject, Service } from "@angular/core";
import { Book } from "../model/book";
import { BookService } from "../services/book.service";

// Se provee por ruta/componente: cada visita hace una carga nueva
@Service({ autoProvided: false })
export class BookStore {

    private readonly bookService = inject(BookService);

    readonly booksResource = httpResource<Book[]>(() => this.bookService.resourceUrl, { defaultValue: [] });

    readonly $books = this.booksResource.value;
    readonly $loading = this.booksResource.isLoading;
    readonly $error = this.booksResource.error;

    reload() {
        this.booksResource.reload();
    }
}
