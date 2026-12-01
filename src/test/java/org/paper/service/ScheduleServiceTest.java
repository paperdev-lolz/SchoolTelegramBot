package org.paper.service;

import java.io.File;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScheduleServiceTest {

    private ScheduleService scheduleService;

    @BeforeEach
    void setUp() {
        File file = new File("src/main/resources/schedules.json");
        scheduleService = new ScheduleService(file, new ObjectMapper());
    }

    @Test
    void testGetLessonsList() {
        List<String> mondayLessons = scheduleService.getLessonsList("7-A", DayOfWeek.MONDAY);
        assertNotNull(mondayLessons);
        assertFalse(mondayLessons.isEmpty());
        assertTrue(mondayLessons.size() >= 5);
    }

    @Test
    void testLiveStatusMorningBeforeStart() {
        String status = scheduleService.getLiveStatusText("7-A", "morning", DayOfWeek.MONDAY, LocalTime.of(7, 30));
        assertTrue(status.contains("hali boshlanmagan"));
        assertTrue(status.contains("1-soat"));
    }

    @Test
    void testLiveStatusMorningDuringFirstLesson() {
        String status = scheduleService.getLiveStatusText("7-A", "morning", DayOfWeek.MONDAY, LocalTime.of(8, 20));
        assertTrue(status.contains("1-soat"));
        assertTrue(status.contains("Tugash vaqti: 08:45"));
    }

    @Test
    void testLiveStatusMorningDuringShortBreak() {
        String status = scheduleService.getLiveStatusText("7-A", "morning", DayOfWeek.MONDAY, LocalTime.of(8, 48));
        assertTrue(status.contains("Tanaffus (5 daqiqa)"));
        assertTrue(status.contains("Keyingi dars: 2-soat"));
    }

    @Test
    void testLiveStatusMorningDuringBigBreak() {
        String status = scheduleService.getLiveStatusText("7-A", "morning", DayOfWeek.MONDAY, LocalTime.of(12, 10));
        assertTrue(status.contains("Katta tanaffus (20 daqiqa)"));
        assertTrue(status.contains("12:25"));
    }

    @Test
    void testLiveStatusMorningAfterSchool() {
        String status = scheduleService.getLiveStatusText("7-A", "morning", DayOfWeek.MONDAY, LocalTime.of(13, 30));
        assertTrue(status.contains("yakunlandi"));
    }

    @Test
    void testLiveStatusAfternoonBeforeStart() {
        String status = scheduleService.getLiveStatusText("7-A", "afternoon", DayOfWeek.MONDAY, LocalTime.of(12, 50));
        assertTrue(status.contains("hali boshlanmagan"));
        assertTrue(status.contains("13:15"));
    }

    @Test
    void testLiveStatusAfternoonDuringLesson() {
        String status = scheduleService.getLiveStatusText("7-A", "afternoon", DayOfWeek.MONDAY, LocalTime.of(13, 30));
        assertTrue(status.contains("1-soat"));
        assertTrue(status.contains("13:55"));
    }

    @Test
    void testLiveStatusAfternoonAfterSchool() {
        String status = scheduleService.getLiveStatusText("7-A", "afternoon", DayOfWeek.MONDAY, LocalTime.of(18, 0));
        assertTrue(status.contains("yakunlandi"));
    }

    @Test
    void testLiveStatusSunday() {
        String status = scheduleService.getLiveStatusText("7-A", "morning", DayOfWeek.SUNDAY, LocalTime.of(10, 0));
        assertTrue(status.contains("Yakshanba") || status.contains("yakshanba"));
    }

    @Test
    void testBackpackChecklist() {
        String checklist = scheduleService.getBackpackChecklist("7-A", DayOfWeek.MONDAY);
        assertNotNull(checklist);
        assertTrue(checklist.contains("Sumka ro'yxati"));
        assertTrue(checklist.contains("Darslik va daftarlar"));
        assertTrue(checklist.contains("Kundalik"));
        assertTrue(checklist.contains("Qalamdon"));
    }

    @Test
    void testEveningReminderText() {
        String reminder = scheduleService.getEveningReminderText("7-A", "morning", DayOfWeek.TUESDAY);
        assertNotNull(reminder);
        assertTrue(reminder.contains("Kechki eslatma"));
        assertTrue(reminder.contains("Seshanba"));
        assertTrue(reminder.contains("08:00"));

        // Sunday target should return null as no school on Sunday
        assertNull(scheduleService.getEveningReminderText("7-A", "morning", DayOfWeek.SUNDAY));
    }

    @Test
    void testLiveStatusProgressBars() {
        // 08:20 in 08:00-08:45 (20/45 min -> 44%)
        String lessonStatus = scheduleService.getLiveStatusText("8-A", "morning", DayOfWeek.MONDAY, LocalTime.of(8, 20));
        assertTrue(lessonStatus.contains("44%"));
        assertTrue(lessonStatus.contains("20/45 daq"));
        assertTrue(lessonStatus.contains("█"));
        assertTrue(lessonStatus.contains("░"));
        assertTrue(lessonStatus.contains("Keyingi dars: 2-soat"));

        // 08:48 in 08:45-08:50 (3/5 min -> 60%)
        String breakStatus = scheduleService.getLiveStatusText("8-A", "morning", DayOfWeek.MONDAY, LocalTime.of(8, 48));
        assertTrue(breakStatus.contains("60%"));
        assertTrue(breakStatus.contains("3/5 daq"));

        // After school -> 100%
        String doneStatus = scheduleService.getLiveStatusText("8-A", "morning", DayOfWeek.MONDAY, LocalTime.of(13, 30));
        assertTrue(doneStatus.contains("100%"));
    }

    @Test
    void testFindSubjectScheduleAndUniqueSubjects() {
        List<String> subjects = scheduleService.getUniqueSubjects("8-A");
        assertFalse(subjects.isEmpty());
        assertTrue(subjects.contains("Fizika"));

        String fizikaResult = scheduleService.findSubjectSchedule("8-A", "morning", "fizika");
        assertTrue(fizikaResult.contains("Payshanba"));
        assertTrue(fizikaResult.contains("Juma"));
        assertTrue(fizikaResult.contains("Haftada jami: 2 soat"));

        // Apostrophe normalization: "ozbekiston" should match "O`zbekiston tarixi"
        String historyResult = scheduleService.findSubjectSchedule("8-A", "morning", "ozbekiston");
        assertTrue(historyResult.contains("Juma"));
        assertTrue(historyResult.contains("Shanba"));

        // Not found should show available subjects
        String missingResult = scheduleService.findSubjectSchedule("8-A", "morning", "astronomia");
        assertTrue(missingResult.contains("topilmadi"));
        assertTrue(missingResult.contains("Sinfingizdagi fanlar"));
    }

    @Test
    void testSubjectAliases() {
        String jtarResult = scheduleService.findSubjectSchedule("8-A", "morning", "jtar");
        assertTrue(jtarResult.contains("Jismoniy tarbiya"));
        assertFalse(jtarResult.contains("Jaxon tarixi"));

        String jtarixiResult = scheduleService.findSubjectSchedule("8-A", "morning", "jtarixi");
        assertTrue(jtarixiResult.contains("Jaxon tarixi"));

        String jahonResult = scheduleService.findSubjectSchedule("8-A", "morning", "jahon");
        assertTrue(jahonResult.contains("Jaxon tarixi"));

        String otarixiResult = scheduleService.findSubjectSchedule("8-A", "morning", "otarixi");
        assertTrue(otarixiResult.contains("O`zbekiston tarixi"));

        String uzResult = scheduleService.findSubjectSchedule("8-A", "morning", "uz");
        assertTrue(uzResult.contains("Ona tili"));

        String momResult = scheduleService.findSubjectSchedule("8-A", "morning", "mom");
        assertTrue(momResult.contains("Ona tili"));

        String moooomResult = scheduleService.findSubjectSchedule("8-A", "morning", "Moooom");
        assertTrue(moooomResult.contains("Ona tili"));

        String enResult = scheduleService.findSubjectSchedule("8-A", "morning", "en");
        assertTrue(enResult.contains("Ingliz tili"));

        String ruResult = scheduleService.findSubjectSchedule("8-A", "morning", "ru");
        assertTrue(ruResult.contains("Rus tili"));

        String mathResult = scheduleService.findSubjectSchedule("8-A", "morning", "math");
        assertTrue(mathResult.contains("Algebra"));
        assertTrue(mathResult.contains("Geometriya"));
    }
}
