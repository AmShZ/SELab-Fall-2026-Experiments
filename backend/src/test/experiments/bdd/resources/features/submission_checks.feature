Feature: Observable submission outcomes

  Background:
    Given a published course with an enrolled student and a published assignment

  Scenario: An enrolled student stores an answer for review
    When the student submits content "پاسخ من" and URL ""
    Then the answer is accepted with content "پاسخ من" and URL ""
    And the instructor sees exactly that answer in the review list

  Scenario: The student can read an instructor's assessment
    Given the student has submitted a text answer
    When the instructor grades the submission with 15 and feedback "خوب"
    Then the student sees grade 15 and feedback "خوب"
    And the grade letter is "ج"

  Scenario: The course report counts a submitted answer
    Given the student has submitted a text answer
    When the instructor requests the course report
    Then the assignment report has 1 submission and participation of 100 percent
