package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ExecuteReturnsEmptyTest {
    @Test
    public void theStatementsReturnEmpty() throws MyException {
        PrgState state = PrgState.of(new NopStmt());
        var num = new ValueExp(new IntValue(1));
        var no = new ValueExp(new BoolValue(false));

        assertTrue(new VarDeclStmt("x",new IntType()).execute(state).isEmpty());
        assertTrue(new AssignStmt("x",num).execute(state).isEmpty());
        assertTrue(new PrintStmt(new VarExp("x")).execute(state).isEmpty());
        assertTrue(new IfStmt(no,new NopStmt(),new NopStmt()).execute(state).isEmpty());
        assertTrue(new CompStmt(new NopStmt(),new NopStmt()).execute(state).isEmpty());
        assertTrue(new NopStmt().execute(state).isEmpty());
        assertTrue(new WhileStmt(no,new NopStmt()).execute(state).isEmpty());
        assertTrue(new VarDeclStmt("r",new RefType(new IntType())).execute(state).isEmpty());
        assertTrue(new NewStmt("r",num).execute(state).isEmpty());
        assertTrue(new WriteHeapStmt("r",num).execute(state).isEmpty());
    }
}
