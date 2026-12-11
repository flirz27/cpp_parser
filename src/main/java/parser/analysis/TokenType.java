package parser.analysis;

/** Token kinds used by the 17 productions of the input grammar. */
public enum TokenType {
    ID("идентификатор"), INTEGER("целое число"),
    IF("«if»"), ELSE("«else»"), TRUE("«true»"), FALSE("«false»"),
    LPAREN("«(»"), RPAREN("«)»"), LBRACE("«{»"), RBRACE("«}»"),
    SEMICOLON("«;»"), ASSIGN("«=»"), OR("«||»"), AND("«&&»"),
    EQ("«==»"), NE("«!=»"), LT("«<»"), LE("«<=»"), GT("«>»"), GE("«>=»"),
    PLUS("«+»"), MINUS("«-»"), EOF("конец текста"), ERROR("недопустимая лексема");

    private final String description;

    TokenType(String description) {
        this.description = description;
    }

    public String description() {
        return description;
    }
}
