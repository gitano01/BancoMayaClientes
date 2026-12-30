pipeline {
    agent any
    tools { jdk 'jdk17' }
    options {
        timeout(time: 60, unit: 'MINUTES')
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '10', artifactNumToKeepStr: '2'))
    }
    environment {
        // Base solo para pruebas; nunca la real
        URL_DB      = 'jdbc:postgresql://postgres:5432/banco_maya_ci'
        DB_USERNAME = 'banco_maya_ci'
        DB_PASSWORD = credentials('bd-ci')
    }
    stages {
        stage('Compilar') {
            steps { sh 'mvn -B -ntp clean test-compile' }
        }
        stage('Pruebas') {
            steps { sh 'mvn -B -ntp test' }
            post { always { junit 'target/surefire-reports/*.xml' } }
        }
        stage('Empaquetar') {
            steps {
                sh 'mvn -B -ntp -DskipTests package'
                archiveArtifacts artifacts: 'target/*.jar', fingerprint: true
            }
        }
        stage('Desplegar') {
            when { anyOf { branch 'develop'; branch 'qa'; branch 'uat'; branch 'main' } } // un ambiente por rama
            steps {
                sh '''
                    curl -sS --no-buffer --max-time 2700 -X POST \
                      "http://desplegador:8070/desplegar/BancoMayaClientes?rama=$BRANCH_NAME&commit=$GIT_COMMIT" | tee despliegue.log
                    tail -n 1 despliegue.log | grep -qx "RESULTADO: OK"
                '''
            }
        }
    }
    post {
        always { // correo a quien subió el commit
            sh """
                curl -sS --max-time 60 -X POST "http://desplegador:8070/avisar/BancoMayaClientes?rama=${env.BRANCH_NAME}&commit=${env.GIT_COMMIT}&resultado=${currentBuild.currentResult}&numero=${env.BUILD_NUMBER}" || true
            """
        }
    }
}
