package parser.gui;

/** Sections available from the Text menu. Pages are bundled in the application. */
enum DocumentationSection {
    TASK("Постановка задачи", "task.html"),
    GRAMMAR("Грамматика", "grammar.html"),
    CLASSIFICATION("Классификация грамматики", "classification.html"),
    METHOD("Метод анализа", "method.html"),
    EXAMPLE("Тестовый пример", "example.html"),
    REFERENCES("Список литературы", "references.html"),
    SOURCE("Исходный код программы", "source.html");

    private final String title;
    private final String resource;

    DocumentationSection(String title, String resource) {
        this.title = title;
        this.resource = resource;
    }

    String title() { return title; }
    String resource() { return resource; }
    @Override public String toString() { return title; }
}
