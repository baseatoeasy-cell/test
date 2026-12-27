# fin3.sh <dir> [tries]: waits for the pieces of the last commit
cd /home/claude/bm
for i in $(seq 1 ${2:-19}); do git fetch -q --depth 1 origin bataille-rushs 2>/dev/null; if [ "$(git show FETCH_HEAD:commit.txt)" = "$(cat /tmp/shab)" ]; then mkdir -p $1; git archive FETCH_HEAD | tar x -C $1; ls $1/*.mp4 | wc -l; echo pret; exit; fi; sleep 29; done; echo pas encore
