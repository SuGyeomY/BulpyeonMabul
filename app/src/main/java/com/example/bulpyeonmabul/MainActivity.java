package com.example.bulpyeonmabul;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import java.util.Random;

public class MainActivity extends AppCompatActivity {

    // 턴 마무리를 위한 컴포넌트 제어용 객체들
    private ActivityResultLauncher<Intent> captchaLauncher;
    private Button globalBtnDice;

    // 16개 보드판 칸(타일)의 ID 배열
    private final int[] tileIds = {
            R.id.tile0, R.id.tile1, R.id.tile2, R.id.tile3, R.id.tile4,
            R.id.tile5, R.id.tile6, R.id.tile7, R.id.tile8, R.id.tile9,
            R.id.tile10, R.id.tile11, R.id.tile12, R.id.tile13, R.id.tile14, R.id.tile15
    };

    private ImageView[] players = new ImageView[4];
    private int[] playerPositions = {0, 0, 0, 0};

    // 각 플레이어의 점수판 데이터 (초기 점수 10점 세팅)
    private int[] playerScores = {10, 10, 10, 10};

    // 각 플레이어의 다음 주사위 배율 보정 변수 (기본값 1.0)
    private double[] playerDiceMultipliers = {1.0, 1.0, 1.0, 1.0};

    // 각 플레이어의 카드 보유 상태 관리 (보유 카드 이름 저장, 없으면 null)
    private String[] playerCards = {null, null, null, null};

    private int currentPlayerTurn = 0;
    private final Random random = new Random();
    private TextView txtDiceVisual;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        txtDiceVisual = findViewById(R.id.txtDiceVisual);
        players[0] = findViewById(R.id.player1);
        players[1] = findViewById(R.id.player2);
        players[2] = findViewById(R.id.player3);
        players[3] = findViewById(R.id.player4);

        Button btnDice = findViewById(R.id.btnDice);

        // ✨ [보정 1] 캡챠 화면 복귀 후 버튼 재활성화를 위해 주사위 참조 주소를 무조건 가장 먼저 백업합니다.
        globalBtnDice = btnDice;

        // ✨ [보정 2] 긴 패키지 경로를 상단 import 구문 기반의 축약형(new ActivityResultContracts.StartActivityForResult())으로 정돈했습니다.
        captchaLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    // 캡챠 미니게임 화면이 완전히 닫히고 돌아왔을 때만 안전하게 다음 사람으로 턴 교대!
                    if (globalBtnDice != null) {
                        completeTurn(globalBtnDice);
                        Toast.makeText(this, "인증 성공! 다음 플레이어 차례입니다.", Toast.LENGTH_SHORT).show();
                    }
                }
        );

        // 주사위 클릭 이벤트
        btnDice.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                btnDice.setEnabled(false); // 연타 방지

                txtDiceVisual.animate()
                        .rotationBy(720)
                        .scaleX(1.2f).scaleY(1.2f)
                        .setDuration(500)
                        .withEndAction(new Runnable() {
                            @Override
                            public void run() {
                                txtDiceVisual.animate().scaleX(1.0f).scaleY(1.0f).setDuration(100).start();

                                // 순수 주사위 랜덤값 구하기
                                int rawDiceValue = random.nextInt(6) + 1;
                                int finalDiceValue = rawDiceValue;

                                // 주사위 배율 보정 처리 (물음표 기믹 반영)
                                double multiplier = playerDiceMultipliers[currentPlayerTurn];
                                if (multiplier != 1.0) {
                                    if (multiplier == 2.0) {
                                        finalDiceValue = rawDiceValue * 2;
                                        Toast.makeText(MainActivity.this, "✨ 주사위 값 2배 버프 적용!", Toast.LENGTH_SHORT).show();
                                    } else if (multiplier == 0.5) {
                                        // 소수점 올림 처리
                                        finalDiceValue = (int) Math.ceil(rawDiceValue / 2.0);
                                        Toast.makeText(MainActivity.this, "📉 주사위 값 절반 디버프 적용(올림)!", Toast.LENGTH_SHORT).show();
                                    }
                                    playerDiceMultipliers[currentPlayerTurn] = 1.0; // 효과 소모 후 초기화
                                }

                                txtDiceVisual.setText(String.valueOf(finalDiceValue));
                                handlePlayerMove(finalDiceValue, btnDice);
                            }
                        }).start();
            }
        });
    }

    // 주사위 값만큼 말을 이동시키는 함수
    private void handlePlayerMove(int diceValue, Button btnDice) {
        String playerName = (currentPlayerTurn + 1) + "번 플레이어";
        Toast.makeText(this, playerName + " " + diceValue + "칸 전진!", Toast.LENGTH_SHORT).show();

        playerPositions[currentPlayerTurn] = (playerPositions[currentPlayerTurn] + diceValue) % 16;
        int targetPos = playerPositions[currentPlayerTurn];

        movePlayerSmoothly(players[currentPlayerTurn], targetPos);

        // 말 이동 완료 연출 시간에 맞춰 효과 체크 함수 호출
        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                checkTileEffect(targetPos, diceValue, btnDice);
            }
        }, 700);
    }

    // 말을 부드럽게 좌표 이동시키는 함수
    private void movePlayerSmoothly(View player, int targetTileIndex) {
        View targetTile = findViewById(tileIds[targetTileIndex]);
        float offset = (currentPlayerTurn * 20);
        float targetX = targetTile.getX() + (targetTile.getWidth() / 4f) + offset;
        float targetY = targetTile.getY() + (targetTile.getHeight() / 4f) + offset;

        player.animate().x(targetX).y(targetY).setDuration(600).start();
    }

    // 도착한 타일 번호별 보드게임 효과 처리
    private void checkTileEffect(int position, int diceValue, Button btnDice) {
        // 규칙 6: 이동 거리만큼 기본 점수 추가
        playerScores[currentPlayerTurn] += diceValue;

        switch (position) {
            case 0: // 시작 칸
                playerScores[currentPlayerTurn] += 5;
                Toast.makeText(this, "시작 칸 보너스! (+5점)", Toast.LENGTH_SHORT).show();
                completeTurn(btnDice);
                break;

            case 1: case 3: case 5: case 11: case 15: // 점수 증가 칸
                playerScores[currentPlayerTurn] += 3;
                Toast.makeText(this, "💰 점수 증가 칸! (+3점)", Toast.LENGTH_SHORT).show();
                completeTurn(btnDice);
                break;

            case 7: case 9: case 13: // 점수 감소 칸
                playerScores[currentPlayerTurn] = Math.max(0, playerScores[currentPlayerTurn] - 3);
                Toast.makeText(this, "💀 점수 감소 칸! (-3점)", Toast.LENGTH_SHORT).show();
                completeTurn(btnDice);
                break;

            case 2: case 10: // 카드 칸 (황금열쇠)
                handleCardTile(btnDice);
                break;

            case 4: case 8: case 12: // 물음표 칸
                handleRandomEventTile(btnDice);
                break;

            case 6: case 14: // 광고 칸
                Toast.makeText(this, "📢 광고 발생! 캡챠를 해결하세요!", Toast.LENGTH_LONG).show();

                // 즉시 completeTurn을 하지 않고, launcher를 통해 캡챠 화면을 안전하게 오픈
                Intent intent = new Intent(this, CaptchaActivity.class);
                captchaLauncher.launch(intent);
                break;
        }
    }

    // ❓ 물음표 칸 돌발 이벤트 연산 로직
    private void handleRandomEventTile(Button btnDice) {
        int activePlayer = currentPlayerTurn;
        String playerName = (activePlayer + 1) + "번 플레이어";

        // res/values/arrays.xml에서 10가지 이벤트 문구 동적 로드
        String[] events = getResources().getStringArray(R.array.random_events);

        int eventIdx = random.nextInt(events.length);
        String chosenEvent = events[eventIdx];

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("❓ 물음표 돌발 이벤트 발동!");
        builder.setMessage(playerName + "님이 모서리 물음표 칸에 도착했습니다!\n\n[결과]\n" + chosenEvent);
        builder.setPositiveButton("확인", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {

                // XML에 정의한 순서(Index) 기반으로 정확하게 핵심 수치 연산 처리
                switch (eventIdx) {
                    case 0: // 1등과 점수 교환
                        int firstPlaceIdx = 0;
                        for (int i = 1; i < 4; i++) {
                            if (playerScores[i] > playerScores[firstPlaceIdx]) firstPlaceIdx = i;
                        }
                        int tempScore1 = playerScores[activePlayer];
                        playerScores[activePlayer] = playerScores[firstPlaceIdx];
                        playerScores[firstPlaceIdx] = tempScore1;
                        Toast.makeText(MainActivity.this, "🥇 1등(" + (firstPlaceIdx+1) + "번)과 점수가 바뀌었습니다!", Toast.LENGTH_SHORT).show();
                        break;

                    case 1: // 꼴등과 점수 교환
                        int lastPlaceIdx = 0;
                        for (int i = 1; i < 4; i++) {
                            if (playerScores[i] < playerScores[lastPlaceIdx]) lastPlaceIdx = i;
                        }
                        int tempScore2 = playerScores[activePlayer];
                        playerScores[activePlayer] = playerScores[lastPlaceIdx];
                        playerScores[lastPlaceIdx] = tempScore2;
                        Toast.makeText(MainActivity.this, "📉 꼴등(" + (lastPlaceIdx+1) + "번)과 점수가 바뀌었습니다!", Toast.LENGTH_SHORT).show();
                        break;

                    case 2: // 랜덤 플레이어와 위치 교환
                        int targetPlayer;
                        do {
                            targetPlayer = random.nextInt(4);
                        } while (targetPlayer == activePlayer);

                        int tempPos = playerPositions[activePlayer];
                        playerPositions[activePlayer] = playerPositions[targetPlayer];
                        playerPositions[targetPlayer] = tempPos;

                        movePlayerSmoothly(players[activePlayer], playerPositions[activePlayer]);
                        movePlayerSmoothly(players[targetPlayer], playerPositions[targetPlayer]);
                        Toast.makeText(MainActivity.this, (targetPlayer + 1) + "번 플레이어와 위치가 교체되었습니다!", Toast.LENGTH_SHORT).show();
                        break;

                    case 3: // 다음 주사위 값 2배 버프 축적
                        playerDiceMultipliers[activePlayer] = 2.0;
                        break;

                    case 4: // 다음 주사위 값 절반 디버프 축적
                        playerDiceMultipliers[activePlayer] = 0.5;
                        break;

                    case 5: // 내 점수 +7
                        playerScores[activePlayer] += 7;
                        break;

                    case 6: // 내 점수 -7
                        playerScores[activePlayer] = Math.max(0, playerScores[activePlayer] - 7);
                        break;

                    case 7: // 모든 플레이어 점수 2배
                        for (int i = 0; i < 4; i++) playerScores[i] *= 2;
                        break;

                    case 8: // 모든 플레이어 점수 절반 (올림)
                        for (int i = 0; i < 4; i++) {
                            playerScores[i] = (int) Math.ceil(playerScores[i] / 2.0);
                        }
                        break;

                    case 9: // 나를 제외한 모든 플레이어 점수 -3
                        for (int i = 0; i < 4; i++) {
                            if (i != activePlayer) {
                                playerScores[i] = Math.max(0, playerScores[i] - 3);
                            }
                        }
                        Toast.makeText(MainActivity.this, "다른 플레이어들의 점수가 깎입니다!", Toast.LENGTH_SHORT).show();
                        break;
                }

                // 테스트용 콘솔 점수 출력
                System.out.println("현재 점수 현황: " + playerScores[0] + ", " + playerScores[1] + ", " + playerScores[2] + ", " + playerScores[3]);
                completeTurn(btnDice);
            }
        });
        builder.setCancelable(false);
        builder.show();
    }

    // 🃏 카드 칸 처리 로직
    private void handleCardTile(Button btnDice) {
        int playerIdx = currentPlayerTurn;

        // res/values/arrays.xml에서 카드 리스트 동적 로드
        String[] randomCardNames = getResources().getStringArray(R.array.golden_keys);
        String newCard = randomCardNames[random.nextInt(randomCardNames.length)];

        // 이미 카드를 가지고 있는 경우 교체 선택 팝업창 출력
        if (playerCards[playerIdx] != null) {
            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setTitle("🃏 카드 교체 선택");
            builder.setMessage((playerIdx + 1) + "번 플레이어님은 이미 [" + playerCards[playerIdx] + "]를 가지고 있습니다.\n새로운 [" + newCard + "]로 교체하시겠습니까?");
            builder.setPositiveButton("교체", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    playerCards[playerIdx] = newCard;
                    Toast.makeText(MainActivity.this, "[" + newCard + "](으)로 교체되었습니다.", Toast.LENGTH_SHORT).show();
                    completeTurn(btnDice);
                }
            });
            builder.setNegativeButton("유지", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    Toast.makeText(MainActivity.this, "기존 카드를 유지합니다.", Toast.LENGTH_SHORT).show();
                    completeTurn(btnDice);
                }
            });
            builder.setCancelable(false);
            builder.show();
        } else {
            // 카드가 없던 상태라면 즉시 획득
            playerCards[playerIdx] = newCard;
            Toast.makeText(this, "🃏 " + (playerIdx + 1) + "번 플레이어 [" + newCard + "] 획득!", Toast.LENGTH_LONG).show();
            completeTurn(btnDice);
        }
    }

    // 턴 종료 및 다음 플레이어 전환 공통 메서드
    private void completeTurn(Button btnDice) {
        currentPlayerTurn = (currentPlayerTurn + 1) % 4;
        btnDice.setEnabled(true); // 주사위 버튼 재활성화
    }
}