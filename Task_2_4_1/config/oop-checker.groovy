checker {
    settings {
        // Куда клонируются репозитории студентов.
        workDir '.oop-checker-work'

        // Ветка необязательна. Если убрать строку, будет использоваться текущая ветка репозитория.
        branch 'main'

        timeoutSeconds 180

        // Доп. задание: активность = количество коммитов за последние N дней.
        activityEnabled true
        activityPeriodDays 30
        requiredCommitsPerMonth 4
        activityMaxScore 1
        includeActivityInGrade true

        // Порог итоговой оценки в процентах от максимума.
        grade 5, 85
        grade 4, 70
        grade 3, 55
    }

    task('2_1_1') {
        title 'Простые числа'
        maxScore 4
        deadline '2026-05-01'
        dir 'Task_2_1_1'

        buildCommand './gradlew compileJava'
        javadocCommand './gradlew javadoc'
        styleCommand './gradlew checkstyleMain'
        testCommand './gradlew test'

        points {
            build 1
            javadoc 1
            style 1
            tests 1
        }
    }

    task('2_3_1') {
        title 'Змейка'
        maxScore 4
        deadline '2026-05-15'
        dir 'Task_2_3_1'

        buildCommand './gradlew compileJava'
        javadocCommand './gradlew javadoc'
        styleCommand './gradlew checkstyleMain'
        testCommand './gradlew test'
    }

    controlPoint('Контрольная точка 1', '2026-05-20') {
        tasks '2_1_1', '2_3_1'
    }

    group('12345') {
        // Эти задачи будут проверяться у всех студентов группы,
        // если у конкретного студента не задан свой список tasks.
        tasks '2_1_1', '2_3_1'

        student('Студент №1') {
            github 'student-one'
            repo 'https://github.com/student-one/oop.git'
        }

        student('Студент №2') {
            github 'student-two'
            repo 'https://github.com/student-two/oop.git'
            tasks '2_3_1'
        }
    }
}
