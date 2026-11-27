package jlox;

import java.math.BigInteger;

public class NativeFunctions {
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

    public static Procedure get() {
        return new Procedure() {
            @Override
            public int arity() {
                return 1;
            }

            @Override
            public Object call(Interpreter interpreter, Object[] arguments) {
                java.util.Scanner scanner = new java.util.Scanner(System.in);
                System.out.print(Interpreter.stringify(arguments[0]));
                return scanner.nextLine();
                // TODO: Improve get() to receive typed input
            }

            @Override
            public String toString() {
                return "<native function> get(message) -> Read from standard input.";
            }
        };
    }

    public static Procedure power() {
        return new Procedure() {
            @Override
            public int arity() {
                return 2;
            }

            @Override
            public Object call(Interpreter interpreter, Object[] arguments) {
                if(!(arguments[0] instanceof Double)) {
                    throw new RuntimeException("base argument must be a number!");
                }
                if(!(arguments[1] instanceof Double)) {
                    throw new RuntimeException("power argument must be a number!");
                }
                return Math.pow((Double) arguments[0], (Double) arguments[1]);
            }

            @Override
            public String toString() {
                return "<native function> power(base, power) -> Returns base ^ power.";
            }
        };
    }

    public static Procedure fact() {
        return new Procedure() {
            @Override
            public int arity() {
                return 1;
            }
            // TODO: BigInteger and BigNumber support on whole lox.
            @Override
            public Object call(Interpreter interpreter, Object[] arguments) {
                if(!(arguments[0] instanceof Double)) {
                    throw new RuntimeException("argument must be an integer!");
                }
                long input = (long) ((Double) arguments[0]).intValue();
                if((Double) arguments[0] != input) {
                    throw new RuntimeException("argument must be an integer!");
                }
                if(input >= 20) {
                    BigInteger result = new BigInteger(String.valueOf(input--));
                    for (; input >= 2; result = result.multiply(new BigInteger(String.valueOf(input--))));
                    return result;
                }
                long result = input--;
                for(; input >= 2; result *= input--);
                return result;
            }

            @Override
            public String toString() {
                return "<native function> fact(input) -> Returns input!; The factoriel of the input.";
            }
        };
    }

    public static Procedure sqrt() {
        return new Procedure() {
            @Override
            public int arity() {
                return 1;
            }
            // TODO: BigInteger and BigNumber support on whole lox.
            @Override
            public Object call(Interpreter interpreter, Object[] arguments) {
                if(!(arguments[0] instanceof Double) || (Double)arguments[0] < 0) {
                    throw new RuntimeException("argument must be an positive number!");
                }
                return Math.sqrt((Double) arguments[0]); // TODO: check which one is more efficient? sqrt or ^0.5 ?
            }

            @Override
            public String toString() {
                return "<native function> fact(input) -> Returns input!; The factoriel of the input.";
            }
        };
    }

    public static void register(Context global) {
        global.define("clock", clock());
        global.define("print", print());
        global.define("get", get());
        global.define("power", power());
        global.define("sqrt", sqrt());
        global.define("fact", fact());
        global.define("exit", exit());
    }
}