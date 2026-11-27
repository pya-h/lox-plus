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
                public Object call(Interpreter interpreter, Object[] arguments) {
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
                public Object call(Interpreter interpreter, Object[] arguments) {
                    for(final Object arg: arguments) {
                        System.out.print(Interpreter.stringify(arg));
                    }
                    System.out.println();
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
                public Object call(Interpreter interpreter, Object[] arguments) {
                    System.exit(((Double) arguments[0]).intValue());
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
            global.define("exit", exit());
        }
    }
}
