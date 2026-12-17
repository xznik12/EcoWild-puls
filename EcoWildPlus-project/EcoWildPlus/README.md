# EcoWild (Paper 26.x)

1. 이 폴더 전체를 GitHub 저장소에 업로드 (main 브랜치)
2. Actions 탭에서 빌드가 끝나면 Releases > `latest` 에 `EcoWildPlus.jar` 생성
3. 서버: `curl -L -o plugins/EcoWildPlus.jar https://github.com/<유저>/<저장소>/releases/download/latest/EcoWild.jar`
   (저장소는 Public 이어야 서버에서 바로 내려받을 수 있음)

Paper API 버전 변경: `gradle.properties` 의 `paperVersion`
