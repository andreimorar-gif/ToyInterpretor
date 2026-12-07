package interpreter.controller;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.ReadHeapExp;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.stmt.*;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import interpreter.repository.Repository;
import interpreter.view.Examples;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class ControllerTest {

    @TempDir
    Path dir;

    private PrgState run(IStmt program) throws MyException, InterruptedException {
        PrgState state = PrgState.of(program);
        var repo = new Repository(state, dir.resolve("log.txt").toString());
        new Controller(repo, false).allStep(); // display off
        return state;
    }
    @Test void example1PrintsTwo() throws MyException, InterruptedException {
        PrgState state = run(Examples.EX1);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(new IntValue(2), state.getOut().get(0));
    }

    @Test void example2PrintsEighteen() throws MyException, InterruptedException {
        PrgState state = run(Examples.EX2);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(new IntValue(18), state.getOut().get(0));
    }

    @Test void example3PrintsTwo() throws MyException,InterruptedException {
        PrgState state = run(Examples.EX3);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(new IntValue(2), state.getOut().get(0));
    }

    @Test
    void logFileContainsTheFourSectionsInOrder() throws Exception {
        run(Examples.EX1);
        String log = Files.readString(dir.resolve("log.txt"));
        int a = log.indexOf("ExeStack:"), b = log.indexOf("SymTable:"),
                c = log.indexOf("Out:"), d = log.indexOf("FileTable:");
        assertTrue(0 <= a && a < b && b < c && c < d);
    }

    @Test
    void fileExampleReadsBothNumbersAndClosesTheFile() throws Exception {
        Path in = dir.resolve("test.in");
        Files.writeString(in, "15\n50\n");
        PrgState s = run(Examples.fileExample(in.toString()));
        assertEquals(new IntValue(15), s.getOut().get(0));
        assertEquals(new IntValue(50), s.getOut().get(1));
        assertTrue(s.getFileTable().toMap().isEmpty());
    }

    @Test
    void fileExampleWithAnEmptyFilePrintsZeroTwice() throws Exception {
        Path in = dir.resolve("empty.in");
        Files.writeString(in,"");
        PrgState s = run(Examples.fileExample(in.toString()));
        assertEquals(new IntValue(0), s.getOut().get(0));
        assertEquals(new IntValue(0), s.getOut().get(1));
    }

    @Test
    void example5PrintsFive() throws MyException,InterruptedException {
        PrgState state = run(Examples.EX5);
        assertEquals(1,state.getOut().size());
        assertEquals(new IntValue(5), state.getOut().get(0));
    }

    @Test
    void example6() throws MyException, InterruptedException {
        PrgState state = run(Examples.EX6);
        assertEquals(Map.of(1,new IntValue(20),
                2,new RefValue(1,new IntType())),
                state.getHeap().getContent());
        assertEquals(Map.of("v",new RefValue(1,new IntType()),
                "a",new RefValue(2,new RefType(new IntType()))),
                state.getSymTable().toMap());
        assertEquals(List.of(new RefValue(1,new IntType()),
                new RefValue(2,new RefType(new IntType()))),
                state.getOut().toList());
    }

    @Test
    void example7() throws MyException, InterruptedException {
        PrgState state = run(Examples.EX7);
        assertEquals(Map.of(1,new IntValue(20),
                        2,new RefValue(1,new IntType())),
                state.getHeap().getContent());
        assertEquals(Map.of("v",new RefValue(1,new IntType()),
                        "a",new RefValue(2,new RefType(new IntType()))),
                state.getSymTable().toMap());
        assertEquals(List.of(new IntValue(20),new IntValue(25)),state.getOut().toList());
    }

    @Test
    void example8() throws MyException, InterruptedException {
        PrgState state = run(Examples.EX8);
        assertEquals(Map.of(1,new IntValue(30)),state.getHeap().getContent());
        assertEquals(Map.of("v",new RefValue(1,new IntType())),state.getSymTable().toMap());
        assertEquals(List.of(new IntValue(20),new IntValue(35)),state.getOut().toList());
    }

    @Test
    void example9PrintsTwentyWithSafeCollector()  throws MyException, InterruptedException {
        PrgState state = run(Examples.EX9);
        assertEquals(List.of(new IntValue(20)),state.getOut().toList());
    }

    @Test
    void example10() throws MyException, InterruptedException {
        PrgState state = run(Examples.EX10);
        assertEquals(List.of(new IntValue(4),new IntValue(3),new IntValue(2),new IntValue(1),new IntValue(0)),
                state.getOut().toList());
    }



    @Test
    void removeCompletedPrgKeepsOnlyRunningStates() throws Exception {
        PrgState running = PrgState.of(new NopStmt());
        PrgState finished = PrgState.of(new NopStmt());
        finished.oneStep();

        var controller = new Controller(new Repository(running, dir.resolve("log.txt").toString()), false);
        assertEquals(List.of(running),
                controller.removeCompletedPrg(new ArrayList<>(List.of(running, finished))));
    }
    @Test
    void example11() throws MyException, InterruptedException {
        PrgState main = PrgState.of(Examples.EX11);
        var repo = new Repository(main, dir.resolve("log.txt").toString());
        new Controller(repo, false).allStep();
        PrgState child = repo.getPrgList().getFirst();

        assertEquals(Map.of("v",new IntValue(10),"a",new RefValue(1,new IntType())),
                main.getSymTable().toMap());
        assertEquals(Map.of("v",new IntValue(32),"a",new RefValue(1,new IntType())),
                child.getSymTable().toMap());
        assertEquals(Map.of(1,new IntValue(30)),main.getHeap().getContent());
        assertEquals(List.of(new IntValue(10),new IntValue(30),new IntValue(32),new IntValue(30)),main.getOut().toList());
    }
    @Test
    void keepsALocationReachableOnlyFromAChildThread() throws MyException, InterruptedException {
        // Ref int r; fork(new(r,20); print(rH(r))); nop; nop
        IStmt program = new CompStmt(new VarDeclStmt("r",new RefType(new IntType())),
                new CompStmt(new ForkStmt(
                        new CompStmt(new NewStmt("r",new ValueExp(new IntValue(20))),
                                new PrintStmt(new ReadHeapExp(new VarExp("r"))))),
                        new CompStmt(new NopStmt(),
                                new NopStmt())));

        PrgState main = run(program);
        assertEquals(List.of(new IntValue(20)),main.getOut().toList());
    }
}