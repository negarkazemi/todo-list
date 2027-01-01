"""Editable SVG source. Run Python 3 to regenerate sequence-add-task.svg."""
from pathlib import Path
from html import escape
W,H=1570,1125
s=[f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">']
s.append('''<defs><marker id="arrow" markerWidth="8" markerHeight="8" refX="7" refY="4" orient="auto"><path d="M0 0L8 4L0 8Z" fill="#334155"/></marker><marker id="open" markerWidth="8" markerHeight="8" refX="7" refY="4" orient="auto"><path d="M0 0L7 4L0 8" fill="none" stroke="#334155"/></marker></defs><rect width="100%" height="100%" fill="white"/>''')
def rect(x,y,w,h,fill='#e8eff7',stroke='#334155',r=0):
    s.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{fill}" stroke="{stroke}"/>')
def text(x,y,t,size=14,anchor='middle',bold=False):
    s.append(f'<text x="{x}" y="{y}" text-anchor="{anchor}" font-family="DejaVu Sans, sans-serif" font-size="{size}" font-weight="{600 if bold else 400}" paint-order="stroke" stroke="white" stroke-width="3" stroke-linejoin="round" fill="#172b41">{escape(t)}</text>')
def line(x1,y1,x2,y2,dash=False,arrow=None):
    s.append(f'<line x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}" stroke="#334155" stroke-width="1.4"'+(' stroke-dasharray="6 5"' if dash else '')+(f' marker-end="url(#{arrow})"' if arrow else '')+'/>')
xs=[85,270,505,735,970,1250,1470]
names=[('User','actor'),('cli : TodoCli',''),('todos : TodoService',''),('accounts : AccountService',''),('lists : TodoListRepository','runtime: InMemoryTodoListRepository'),('snapshot : TodoList',''),('task : Task','')]
text(W/2,35,'Sequence diagram | US07 Add task',24,bold=True)
for x,(n,sub) in zip(xs,names):
    w=155 if x in (85,270,1470) else 200 if x==735 else 218 if x!=970 else 245
    if x==1470: continue
    rect(x-w/2,65,w,56,r=5);text(x,88,n,13,bold=True)
    if sub:text(x,107,sub,11)
    line(x,121,x,1050,True)
# Each message is positioned against its actual lifeline. Storage calls use RepositoryAccess.read/write.
def msg(a,b,y,label,ret=False):
    line(xs[a],y,xs[b],y,ret,'open' if ret else 'arrow')
    text((xs[a]+xs[b])/2,y-7,label,13)
def selfmsg(a,y,label):
    x=xs[a];s.append(f'<path d="M{x} {y} h45 v27 h-45" fill="none" stroke="#334155" marker-end="url(#arrow)"/>');text(x+49,y-7,label,12,'start')
def frame(x,y,w,h,kind,guard):
    rect(x,y,w,h,'none','#52677c');rect(x,y,67,25,'#e8eff7');text(x+33,y+17,kind,13,bold=True);text(x+80,y+18,guard,13,'start')
msg(0,1,153,'Choose 7; enter inputs')
msg(1,2,198,'addTask(listId, title, priority, deadline)')
frame(10,208,1540,805,'alt','[authenticated; owned list found; validations and update succeed]')
msg(2,3,269,'requireCurrentUserId()')
msg(3,2,300,'ownerId',True)
msg(2,4,328,'findById(listId)')
msg(4,2,370,'Optional<TodoList> (copy)',True)

selfmsg(2,455,'Create TaskDetails; today = LocalDate.now(clock)')
msg(2,4,514,'nextTaskId()')
msg(4,2,554,'taskId',True)
msg(2,5,606,'addTask(taskId, details, today)')
rect(1395,632,150,42,r=5);text(1470,657,'task : Task',13,bold=True)
line(1470,674,1470,1050,True)
line(xs[5],653,1395,653,False,'arrow');text(1325,646,'«create» Task(...)',12)
msg(6,5,697,'PENDING task',True)
msg(5,2,737,'task',True)
msg(2,4,783,'update(snapshot)')
msg(4,2,825,'success (copy committed)',True)
msg(2,1,868,'TaskView',True)
msg(1,0,909,'Task created. ID: …',True)
line(10,930,1550,930,True)
text(28,950,'[authentication / not found / not owned / validation / repository error: stop at failed step]',13,'start',True)
msg(2,1,979,'DomainException / DataAccessException',True)
msg(1,0,1002,'Appropriate error',True)
text(20,1080,'Repository calls are mediated by RepositoryAccess; absent results and RepositoryException are distinct.',14,'start')
text(20,1104,'CLI parsing failure occurs before the service call. Failed service steps do not reach a successful update.',13,'start')
s.append('</svg>')
Path(__file__).with_suffix('.svg').write_text('\n'.join(s),encoding='utf-8')
