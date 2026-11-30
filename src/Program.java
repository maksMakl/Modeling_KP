import petriobj.Model;
import petriobj.ModelState;
import petriobj.PetriObject;
import petriobj.delay.Delay;
import petriobj.delay.Distribution;
import petriobj.elements.Arc;
import petriobj.elements.Position;
import petriobj.elements.Transition;

void main() throws IOException {
    Model model = buildModel(10_000_000);
    //ModelState startState = ModelState.loadFromFile("state.tsv");
    //model.applyState(startState);
    model.run();
    model.printResults();

    //model.saveStats("./test.csv");
    //ModelState endState = model.captureState();
    //endState.saveToFile("state.tsv");
}

public static Model buildModel(double tMod) {
    // --- Shared & Terminal Positions ---
    Position genOut = new Position("Вихід генератора", 0);
    Position primaryDefect = new Position("Брак первинної обробки", 0);
    Position secondaryIn = new Position("Вхід вторинної обробки", 0);
    Position waste = new Position("Відходи", 0);


    Position capacity1 = new Position("Місткість верстату 1", 1);
    Position capacity2 = new Position("Місткість верстату 2", 1);

    // --- Генератор ---
    Position genLoop = new Position("Генерація", 1);
    Position createdCount = new Position("Кількість надходжень", 0);

    Arc[] arrivalIn = new Arc[1];
    Arc[] arrivalOut = new Arc[3];
    Transition arrival = new Transition(
            "Надходження",
            new Delay(Distribution.EXP, 50.0),
            1.0,
            arrivalIn,
            arrivalOut
    );
    arrivalIn[0] = new Arc(genLoop, arrival, 1);
    arrivalOut[0] = new Arc(arrival, genLoop, 1);
    arrivalOut[1] = new Arc(arrival, genOut, 1);
    arrivalOut[2] = new Arc(arrival, createdCount, 1);

    PetriObject generator = new PetriObject(
            "Генератор",
            new Position[]{genLoop, genOut, createdCount},
            new Transition[]{arrival},
            new Arc[]{arrivalIn[0], arrivalOut[0], arrivalOut[1], arrivalOut[2]},
            0
    );

    // --- Первинна обробка ---
    PetriObject primaryMachine1 = buildPrimaryProcessing(
            "Первинна обробка на верстаті 1",
            genOut,
            capacity1,
            primaryDefect,
            secondaryIn,
            40.0, // r = exp(40)
            0.04,  // p = 0.04
            1
    );

    PetriObject primaryMachine2 = buildPrimaryProcessing(
            "Первинна обробка на верстаті 2",
            genOut,
            capacity2,
            primaryDefect,
            secondaryIn,
            60.0, // r = exp(60)
            0.08,  // p = 0.08
            0
    );

    PetriObject primaryMachine2Rework = buildPrimaryProcessing(
            "Первинна обробка на верстаті 2 (повторна)",
            primaryDefect,
            capacity2,
            waste,
            secondaryIn,
            60.0, // r = exp(60)
            0.08,  // p = 0.08
            0
    );

    // --- Вторинна обробка ---
    Position dupQueue1 = new Position("Деталі, що пройшли первинну обробку (1)", 0);
    Position dupQueue2 = new Position("Деталі, що пройшли первинну обробку (2)", 0);
    Position secCapacity1 = new Position("Місткість верстату 1", 1);
    Position secCapacity2 = new Position("Місткість верстату 2", 1);
    Position readyForMachine2 = new Position("Готовність другого верстату", 0);
    Position processed = new Position("Оброблені деталі", 0);

    Arc[] dupIn = new Arc[1];
    Arc[] dupOut = new Arc[2];
    Transition duplicatePos = new Transition(
            "Дублювання позиції",
            new Delay(Distribution.NONE, 0.0),
            1.0,
            dupIn,
            dupOut
    );
    dupIn[0] = new Arc(secondaryIn, duplicatePos, 1);
    dupOut[0] = new Arc(duplicatePos, dupQueue1, 1);
    dupOut[1] = new Arc(duplicatePos, dupQueue2, 1);

    Arc[] sec1In = new Arc[3];
    Arc[] sec1Out = new Arc[2];
    Transition secProc1 = new Transition(
            "Вторинна обробка на першому верстаті",
            new Delay(Distribution.EXP, 100.0),
            0.5,
            sec1In,
            sec1Out
    );
    sec1In[0] = new Arc(dupQueue1, secProc1, 1);
    sec1In[1] = new Arc(dupQueue2, secProc1, 1);
    sec1In[2] = new Arc(secCapacity1, secProc1, 1);
    sec1Out[0] = new Arc(secProc1, secCapacity1, 1);
    sec1Out[1] = new Arc(secProc1, processed, 1);

    Arc[] connect2In = new Arc[3];
    Arc[] connect2Out = new Arc[1];
    Transition connectMachine2 = new Transition(
            "Підключення другого верстату",
            new Delay(Distribution.NONE, 0.0),
            0.5,
            connect2In,
            connect2Out
    );
    connect2In[0] = new Arc(dupQueue1, connectMachine2, 1);
    connect2In[1] = new Arc(dupQueue2, connectMachine2, 3, true); // Informational arc
    connect2In[2] = new Arc(secCapacity2, connectMachine2, 1);
    connect2Out[0] = new Arc(connectMachine2, readyForMachine2, 1);

    Arc[] sec2In = new Arc[2];
    Arc[] sec2Out = new Arc[2];
    Transition secProc2 = new Transition(
            "Вторинна обробка на другому верстаті",
            new Delay(Distribution.EXP, 100.0),
            0.5,
            sec2In,
            sec2Out
    );
    sec2In[0] = new Arc(dupQueue2, secProc2, 1);
    sec2In[1] = new Arc(readyForMachine2, secProc2, 1);
    sec2Out[0] = new Arc(secProc2, secCapacity2, 1);
    sec2Out[1] = new Arc(secProc2, processed, 1);

    PetriObject secondaryProcessing = new PetriObject(
            "Вторинна обробка",
            new Position[]{
                    secondaryIn, dupQueue1, dupQueue2,
                    secCapacity1, secCapacity2, readyForMachine2, processed
            },
            new Transition[]{duplicatePos, secProc1, connectMachine2, secProc2},
            new Arc[]{
                    dupIn[0], dupOut[0], dupOut[1],
                    sec1In[0], sec1In[1], sec1In[2], sec1Out[0], sec1Out[1],
                    connect2In[0], connect2In[1], connect2In[2], connect2Out[0],
                    sec2In[0], sec2In[1], sec2Out[0], sec2Out[1]
            },
            0
    );

    return new Model(
            new PetriObject[]{
                    generator,
                    primaryMachine1,
                    primaryMachine2,
                    primaryMachine2Rework,
                    secondaryProcessing
            },
            tMod
    );
}

private static PetriObject buildPrimaryProcessing(
        String objectName,
        Position inputPos,
        Position machineCapacity,
        Position defectOut,
        Position successOut,
        double meanProcessingTime,
        double defectProbability,
        int priority
) {
    Position processedBuffer = new Position("Оброблено (" + objectName + ")", 0);

    Arc[] procIn = new Arc[2];
    Arc[] procOut = new Arc[2];
    Transition processing = new Transition(
            "Обробка на верстаті",
            new Delay(Distribution.EXP, meanProcessingTime),
            1.0,
            procIn,
            procOut
    );
    procIn[0] = new Arc(inputPos, processing, 1);
    procIn[1] = new Arc(machineCapacity, processing, 1);
    procOut[0] = new Arc(processing, machineCapacity, 1);
    procOut[1] = new Arc(processing, processedBuffer, 1);

    Arc[] defectIn = new Arc[1];
    Arc[] defectOutArc = new Arc[1];
    Transition defect = new Transition(
            "Брак",
            new Delay(Distribution.NONE, 0.0),
            defectProbability,
            defectIn,
            defectOutArc
    );
    defectIn[0] = new Arc(processedBuffer, defect, 1);
    defectOutArc[0] = new Arc(defect, defectOut, 1);

    Arc[] successIn = new Arc[1];
    Arc[] successOutArc = new Arc[1];
    Transition success = new Transition(
            "Успішна обробка",
            new Delay(Distribution.NONE, 0.0),
            1.0 - defectProbability,
            successIn,
            successOutArc
    );
    successIn[0] = new Arc(processedBuffer, success, 1);
    successOutArc[0] = new Arc(success, successOut, 1);

    return new PetriObject(
            objectName,
            new Position[]{inputPos, machineCapacity, processedBuffer, defectOut, successOut},
            new Transition[]{processing, defect, success},
            new Arc[]{
                    procIn[0], procIn[1], procOut[0], procOut[1],
                    defectIn[0], defectOutArc[0],
                    successIn[0], successOutArc[0]
            },
            priority
    );
}
