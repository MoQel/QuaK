package edu.kit.quak.core.filesystem.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.kit.quak.shared.tags.UnitTest;
import org.junit.jupiter.api.Test;

@UnitTest
class FileElementContainerNamingTest {

    @Test
    void nextFreeChildName_numbersBeforeExtension() {
        Project project = new Project("Demo");
        project.addChild(new File("bell.qasm", project.getId()));
        project.addChild(new File("Bell (2).qasm", project.getId()));

        assertEquals("other.qasm", project.nextFreeChildName("other.qasm"));
        assertEquals("bell (3).qasm", project.nextFreeChildName("bell.qasm"));
    }

    @Test
    void nextFreeChildName_numbersNamesWithoutExtension() {
        Project project = new Project("Demo");
        project.addChild(new Directory("src", project.getId()));

        assertEquals("src (2)", project.nextFreeChildName("src"));
    }
}
