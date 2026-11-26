package jlox;

public class Functions {
    public static class NativeFunctions {
        public static Procedure clock() {
            return new Procedure() {
                @Override
                public int arity() {
                    return 0;
                }

                @Override
                public Object call(Interpretter interpretter, Expression[] arguments) {
                    return (long) System.currentTimeMillis();
                }

                @Override
                public String toString() {
                    return "<native function> clock() -> Unix time.";
                }
            };
        }

        public static Procedure print() {
            return new Procedure() {
                @Override
                public int arity() {
                    return -1; // -1 means infinite.
                }

                @Override
                public Object call(Interpretter interpretter, Expression[] arguments) {
                    for(final Expression arg: arguments) {
                        System.out.println(Interpretter.stringify(interpretter.evaluate(arg)));
                    }
                    return null;
                }

                @Override
                public String toString() {
                    return "<native function> print(...params: Any) -> Unix time.";
                }
            };
        }

        public static Procedure exit() {
            return new Procedure() {
                @Override
                public int arity() {
                    return 1;
                }

                @Override
                public Object call(Interpretter interpretter, Expression[] arguments) {
                    int status = (int)interpretter.evaluate(arguments[0]);
                    System.exit(status);
                    return null;
                }

                @Override
                public String toString() {
                    return "<native function> exit(status: Number): Exit the program with status.";
                }
            };
        }

        public static void register(Context global) {
            global.define("clock", clock());
            global.define("print", print());
            global.define("null", exit());
        }
    }
}
