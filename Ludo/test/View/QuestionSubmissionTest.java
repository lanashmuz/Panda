package View;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JButton;
import javax.swing.SwingUtilities;

import org.junit.Test;

import Model.Question;
import Model.QuestionService;

/** Tests the real question panel without opening a window or accessing the database. */
public class QuestionSubmissionTest {

    private static Question example(String difficulty) {
        return new Question("SUBMIT_TEST","Choose the correct answer",List.of("A","B","C","D"),0,
                "An explanation.",difficulty,"Testing","Test only");
    }

    private static JButton button(Container root,String name) {
        for (Component child:root.getComponents()) {
            if (child instanceof JButton b && name.equals(b.getName())) return b;
            if (child instanceof Container nested) {
                JButton b=button(nested,name);
                if(b!=null)return b;
            }
        }
        return null;
    }

    @Test public void submitStartsDisabledAndCannotCommitWithoutSelection() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            AtomicInteger callbacks = new AtomicInteger();
            var panel = new QuestionDialog.QuestionPanel(example("Easy"),"Panda",i->callbacks.incrementAndGet());
            JButton submit=button(panel,"question.submit");
            assertNotNull(submit);
            assertTrue(submit.isVisible());
            assertFalse(submit.isEnabled());
            submit.doClick(0);
            assertEquals(-1,panel.pendingAnswerIndex());
            assertEquals(-1,panel.committedAnswerIndex());
            assertEquals(0,callbacks.get());
            assertFalse(panel.canContinue());
        });
    }

    @Test public void selectionCanChangeWithoutSubmittingOrRevealingTheAnswer() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            AtomicInteger callbacks = new AtomicInteger();
            var panel=new QuestionDialog.QuestionPanel(example("Hard"),"Panda",i->callbacks.incrementAndGet());
            JButton first=button(panel,"question.answer.0"), second=button(panel,"question.answer.2");
            first.doClick(0);
            assertTrue(first.isSelected());
            second.doClick(0);
            assertFalse(first.isSelected());
            assertTrue(second.isSelected());
            assertEquals(2,panel.pendingAnswerIndex());
            assertEquals(-1,panel.committedAnswerIndex());
            assertEquals(0,callbacks.get());
            assertTrue(first.isEnabled());
            assertTrue(second.isEnabled());
            assertTrue(button(panel,"question.submit").isEnabled());
            assertFalse(panel.canContinue());
        });
    }

    @Test public void submissionCommitsExactlyOnceAndLocksEveryAnswer() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            AtomicInteger callbacks=new AtomicInteger(), committed=new AtomicInteger(-1);
            var panel=new QuestionDialog.QuestionPanel(example("Medium"),"Panda",i->{callbacks.incrementAndGet();committed.set(i);});
            JButton submit=button(panel,"question.submit");
            button(panel,"question.answer.1").doClick(0);
            button(panel,"question.answer.0").doClick(0);
            submit.doClick(0);
            submit.doClick(0);
            button(panel,"question.answer.2").doClick(0);
            assertEquals(1,callbacks.get());
            assertEquals(0,committed.get());
            assertEquals(0,panel.committedAnswerIndex());
            assertFalse(submit.isEnabled());
            for(int i=0;i<4;i++) assertFalse(button(panel,"question.answer."+i).isEnabled());
            assertFalse(panel.canContinue());
            panel.showResult(true,0);
            assertTrue(panel.canContinue());
            assertFalse(submit.isVisible());
            assertTrue(button(panel,"question.continue").isVisible());
        });
    }

    @Test public void submittedCorrectAndIncorrectAnswersPreserveAllDifficultyMovementValues() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            for(String difficulty:List.of("Easy","Medium","Hard")){
                int expected=difficulty.equals("Easy")?1:difficulty.equals("Medium")?2:3;
                for(int answer: new int[]{0,1}) {
                    Question q=example(difficulty);
                    QuestionService service=new QuestionService(d->List.of(q));
                    AtomicReference<QuestionDialog.QuestionPanel> ref=new AtomicReference<>();
                    AtomicInteger movement=new AtomicInteger(), callbacks=new AtomicInteger();
                    var panel=new QuestionDialog.QuestionPanel(q,"Panda",i->{
                        callbacks.incrementAndGet();
                        movement.set(service.calculateMovementSteps(q,i));
                        ref.get().showResult(q.isCorrectAnswer(i),q.getCorrectAnswerIndex());
                    });
                    ref.set(panel);
                    button(panel,"question.answer."+(1-answer)).doClick(0);
                    button(panel,"question.answer."+answer).doClick(0);
                    assertEquals(0,callbacks.get());
                    assertEquals(0,movement.get());
                    button(panel,"question.submit").doClick(0);
                    assertEquals(1,callbacks.get());
                    assertEquals(answer==0?expected:-expected,movement.get());
                    assertEquals(answer,panel.committedAnswerIndex());
                    assertTrue(panel.canContinue());
                }
            }
        });
    }
}
